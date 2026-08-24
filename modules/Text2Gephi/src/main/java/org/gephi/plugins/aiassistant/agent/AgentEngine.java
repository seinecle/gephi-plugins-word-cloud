package org.gephi.plugins.aiassistant.agent;

import com.google.gson.JsonObject;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.gephi.plugins.aiassistant.provider.ModelProvider;
import org.gephi.plugins.aiassistant.provider.ProviderException;
import org.gephi.plugins.aiassistant.provider.ProviderRequest;
import org.gephi.plugins.aiassistant.provider.ProviderResponse;
import org.gephi.plugins.aiassistant.provider.ReasoningEffort;
import org.gephi.plugins.aiassistant.provider.ToolCall;
import org.gephi.plugins.aiassistant.safety.ConfirmationService;
import org.gephi.plugins.aiassistant.safety.UndoService;
import org.gephi.plugins.aiassistant.tool.GephiTool;
import org.gephi.plugins.aiassistant.tool.ToolContext;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;

public final class AgentEngine implements AutoCloseable {
    private final ModelProvider provider; private final ToolRegistry registry; private final ConfirmationService confirmations; private final UndoService undo;
    private final GraphContextBuilder graphContext; private final SystemPromptFactory prompts; private final ExecutorService executor; private final ExecutorService readExecutor; private final int maxCycles; private final Duration confirmationTimeout; private final String model; private final boolean autoSnapshot; private final ResponseVerbosity verbosity; private final ReasoningEffort reasoningEffort; private final ToolSelectionPolicy toolSelection=new ToolSelectionPolicy();
    public AgentEngine(ModelProvider provider, String model, ToolRegistry registry, ConfirmationService confirmations, UndoService undo, GraphContextBuilder graphContext, SystemPromptFactory prompts, ExecutorService executor, int maxCycles, Duration confirmationTimeout, boolean autoSnapshot) {
        this(provider,model,registry,confirmations,undo,graphContext,prompts,executor,maxCycles,confirmationTimeout,autoSnapshot,ResponseVerbosity.DEFAULT,ReasoningEffort.LOW);
    }
    public AgentEngine(ModelProvider provider, String model, ToolRegistry registry, ConfirmationService confirmations, UndoService undo, GraphContextBuilder graphContext, SystemPromptFactory prompts, ExecutorService executor, int maxCycles, Duration confirmationTimeout, boolean autoSnapshot, ResponseVerbosity verbosity) {
        this(provider,model,registry,confirmations,undo,graphContext,prompts,executor,maxCycles,confirmationTimeout,autoSnapshot,verbosity,ReasoningEffort.LOW);
    }
    public AgentEngine(ModelProvider provider, String model, ToolRegistry registry, ConfirmationService confirmations, UndoService undo, GraphContextBuilder graphContext, SystemPromptFactory prompts, ExecutorService executor, int maxCycles, Duration confirmationTimeout, boolean autoSnapshot, ResponseVerbosity verbosity, ReasoningEffort reasoningEffort) {
        this.provider = Objects.requireNonNull(provider); this.model = Objects.requireNonNull(model); this.registry = Objects.requireNonNull(registry); this.confirmations = Objects.requireNonNull(confirmations); this.undo = Objects.requireNonNull(undo); this.graphContext = Objects.requireNonNull(graphContext); this.prompts = Objects.requireNonNull(prompts); this.executor = Objects.requireNonNull(executor); if (maxCycles < 1) throw new IllegalArgumentException(); this.maxCycles = maxCycles; this.confirmationTimeout = confirmationTimeout; this.autoSnapshot = autoSnapshot; this.verbosity=Objects.requireNonNull(verbosity);this.reasoningEffort=Objects.requireNonNull(reasoningEffort);this.readExecutor=Executors.newFixedThreadPool(3,r->{Thread t=new Thread(r,"text2gephi-read-tool");t.setDaemon(true);return t;});
    }
    public CompletableFuture<String> submit(AgentSession session, String userPrompt, Consumer<AgentEvent> events) {
        if (userPrompt == null || userPrompt.isBlank()) return CompletableFuture.failedFuture(new IllegalArgumentException("Prompt is empty"));
        CancellationToken cancellation = new CancellationToken(); if (!session.begin(cancellation)) return CompletableFuture.failedFuture(new IllegalStateException("A prompt is already active in this workspace"));
        events.accept(AgentEvent.of(AgentEvent.Type.STARTED, "Prompt started")); session.conversation().add(ChatMessage.user(userPrompt.strip()));
        return CompletableFuture.supplyAsync(() -> run(session, userPrompt, cancellation, events), executor).whenComplete((r, e) -> session.end(cancellation));
    }
    private String run(AgentSession session, String userPrompt, CancellationToken cancellation, Consumer<AgentEvent> events) {
        try {
            long contextStarted=System.nanoTime();
            String currentContext=graphContext.build(userPrompt);
            var selectedTools=toolSelection.select(userPrompt,registry);
            emitMetrics(events,"prepared",new JsonObject(),contextStarted,selectedTools.size());
            String previousResponseId=null;
            List<ChatMessage> incremental=List.of();
            for (int cycle = 1; cycle <= maxCycles; cycle++) {
                cancellation.throwIfCancelled(); List<ChatMessage> requestMessages = new ArrayList<>(); requestMessages.add(ChatMessage.system(prompts.create(currentContext,verbosity,userPrompt)));
                boolean statefulOpenAi=previousResponseId!=null&&"openai".equals(provider.id());
                requestMessages.addAll(statefulOpenAi?incremental:session.conversation().boundedMessages(24,12000));
                long providerStarted=System.nanoTime();
                ProviderResponse response = provider.complete(new ProviderRequest(model, requestMessages, selectedTools, outputBudget(),statefulOpenAi?previousResponseId:null,cacheKey(selectedTools),apiVerbosity(),reasoningEffort), cancellation, delta -> events.accept(AgentEvent.of(AgentEvent.Type.TEXT_DELTA, delta)));
                JsonObject providerMetrics=new JsonObject();providerMetrics.addProperty("cycle",cycle);providerMetrics.addProperty("tools_sent",selectedTools.size());providerMetrics.addProperty("input_tokens",response.usage().inputTokens());providerMetrics.addProperty("output_tokens",response.usage().outputTokens());providerMetrics.addProperty("cached_tokens",response.usage().cachedTokens());providerMetrics.addProperty("reasoning_tokens",response.usage().reasoningTokens());emitMetrics(events,"provider",providerMetrics,providerStarted,-1);
                previousResponseId=response.requestId();
                session.conversation().add(ChatMessage.assistant(response.text(), response.toolCalls()));
                if (response.toolCalls().isEmpty()) { events.accept(AgentEvent.of(AgentEvent.Type.COMPLETED, response.text())); return response.text(); }
                int before=session.conversation().messages().size();
                boolean mutated=executeCalls(session,response.toolCalls(),cancellation,events);
                List<ChatMessage> after=session.conversation().messages();incremental=List.copyOf(after.subList(before,after.size()));
                if(mutated){long refreshStarted=System.nanoTime();currentContext=graphContext.build(userPrompt);emitMetrics(events,"context_refreshed",new JsonObject(),refreshStarted,-1);}
            }
            throw new ProviderException(ProviderException.Kind.INVALID_RESPONSE, "The agent reached the maximum of " + maxCycles + " tool cycles");
        } catch (ProviderException e) {
            if (e.kind() == ProviderException.Kind.CANCELLED) events.accept(AgentEvent.of(AgentEvent.Type.CANCELLED, "Cancelled")); else events.accept(AgentEvent.of(AgentEvent.Type.ERROR, e.getMessage())); throw e;
        } catch (RuntimeException e) { events.accept(AgentEvent.of(AgentEvent.Type.ERROR, e.getMessage())); throw e; }
    }
    private boolean executeCalls(AgentSession session,List<ToolCall> calls,CancellationToken cancellation,Consumer<AgentEvent> events){
        boolean parallel=calls.size()>1&&calls.stream().allMatch(call->{GephiTool tool=registry.find(call.name());return tool!=null&&tool.isAvailable()&&tool.definition().risk()==ToolRisk.READ_ONLY;});
        if(!parallel){boolean mutated=false;for(ToolCall call:calls){GephiTool tool=registry.find(call.name());if(tool!=null&&tool.definition().risk()!=ToolRisk.READ_ONLY)mutated=true;executeCall(session,call,cancellation,events);}return mutated;}
        List<CompletableFuture<ToolResult>> futures=new ArrayList<>();
        for(ToolCall call:calls){events.accept(toolEvent(AgentEvent.Type.TOOL_STARTED,call,null));futures.add(CompletableFuture.supplyAsync(()->registry.execute(call.name(),call.arguments(),new ToolContext(cancellation,confirmations,undo,false)),readExecutor));}
        for(int i=0;i<calls.size();i++){ToolCall call=calls.get(i);ToolResult result=futures.get(i).join();session.conversation().add(ChatMessage.tool(call.id(),result.toJson().toString()));AgentEvent.Type type=switch(result.status()){case SUCCESS->AgentEvent.Type.TOOL_SUCCEEDED;case FAILED->AgentEvent.Type.TOOL_FAILED;case REFUSED->AgentEvent.Type.TOOL_REFUSED;case CANCELLED->AgentEvent.Type.TOOL_CANCELLED;};events.accept(toolEvent(type,call,result));}
        return false;
    }
    private void executeCall(AgentSession session, ToolCall call, CancellationToken cancellation, Consumer<AgentEvent> events) {
        GephiTool tool = registry.find(call.name());
        if (tool == null || !tool.isAvailable()) { ToolResult result = ToolResult.failed("Unknown or unavailable tool: " + call.name()); session.conversation().add(ChatMessage.tool(call.id(), result.toJson().toString())); events.accept(toolEvent(AgentEvent.Type.TOOL_FAILED, call, result)); return; }
        events.accept(toolEvent(AgentEvent.Type.TOOL_STARTED, call, null)); ToolRisk risk = tool.definition().risk();
        if (risk != ToolRisk.READ_ONLY && risk != ToolRisk.REVERSIBLE) {
            boolean accepted;
            try { accepted = confirmations.confirm(new ConfirmationService.Request(call.id(), tool.definition(), call.arguments(), target(call.arguments()), risk == ToolRisk.DESTRUCTIVE && undo.available()), confirmationTimeout).get(confirmationTimeout.toMillis(), TimeUnit.MILLISECONDS); }
            catch (Exception e) { accepted = false; }
            if (!accepted) { ToolResult result = ToolResult.refused("User refused or confirmation timed out"); session.conversation().add(ChatMessage.tool(call.id(), result.toJson().toString())); events.accept(toolEvent(AgentEvent.Type.TOOL_REFUSED, call, result)); return; }
            if (risk == ToolRisk.DESTRUCTIVE && autoSnapshot && !call.name().equals("undo_last_destructive_action")) { UndoService.Snapshot snapshot = undo.snapshot(call.name()); if (!snapshot.created()) events.accept(AgentEvent.of(AgentEvent.Type.ERROR, "Undo snapshot unavailable: " + snapshot.message())); }
        }
        ToolResult result = registry.execute(call.name(), call.arguments(), new ToolContext(cancellation, confirmations, undo, false)); session.conversation().add(ChatMessage.tool(call.id(), result.toJson().toString()));
        AgentEvent.Type type = switch (result.status()) { case SUCCESS -> AgentEvent.Type.TOOL_SUCCEEDED; case FAILED -> AgentEvent.Type.TOOL_FAILED; case REFUSED -> AgentEvent.Type.TOOL_REFUSED; case CANCELLED -> AgentEvent.Type.TOOL_CANCELLED; }; events.accept(toolEvent(type, call, result));
    }
    private static AgentEvent toolEvent(AgentEvent.Type type, ToolCall call, ToolResult result) { JsonObject d = new JsonObject(); d.add("arguments", call.arguments()); if (result != null) d.add("result", result.toJson()); return new AgentEvent(type, null, result == null ? call.name() : result.message(), call.name(), d); }
    private static String target(JsonObject args) { for (String key : List.of("path", "file", "workspace", "id", "name", "node_id")) if (args.has(key)) return args.get(key).getAsString(); return "current workspace"; }
    private int outputBudget(){return switch(verbosity){case VERY_CONCISE->256;case DEFAULT->1024;case VERBOSE->2048;};}
    private String apiVerbosity(){return switch(verbosity){case VERY_CONCISE->"low";case DEFAULT->"medium";case VERBOSE->"high";};}
    private String cacheKey(List<org.gephi.plugins.aiassistant.tool.ToolDefinition> tools){return "text2gephi-"+SystemPromptFactory.VERSION+"-"+model.hashCode()+"-"+tools.stream().map(org.gephi.plugins.aiassistant.tool.ToolDefinition::name).toList().hashCode();}
    private static void emitMetrics(Consumer<AgentEvent> events,String phase,JsonObject details,long started,int tools){details.addProperty("phase",phase);details.addProperty("duration_ms",(System.nanoTime()-started)/1_000_000);if(tools>=0)details.addProperty("tools_sent",tools);events.accept(new AgentEvent(AgentEvent.Type.METRICS,null,phase,null,details));}
    @Override public void close() { executor.shutdownNow();readExecutor.shutdownNow(); }
}
