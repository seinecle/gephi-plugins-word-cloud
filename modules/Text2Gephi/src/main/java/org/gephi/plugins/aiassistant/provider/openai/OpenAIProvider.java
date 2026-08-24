package org.gephi.plugins.aiassistant.provider.openai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.gephi.plugins.aiassistant.provider.HttpProviderSupport;
import org.gephi.plugins.aiassistant.provider.ModelProvider;
import org.gephi.plugins.aiassistant.provider.ProviderCapabilities;
import org.gephi.plugins.aiassistant.provider.ProviderConfiguration;
import org.gephi.plugins.aiassistant.provider.ProviderJson;
import org.gephi.plugins.aiassistant.provider.ProviderRequest;
import org.gephi.plugins.aiassistant.provider.ProviderResponse;
import org.gephi.plugins.aiassistant.provider.ProviderStreamListener;
import org.gephi.plugins.aiassistant.provider.ProviderUsage;
import org.gephi.plugins.aiassistant.provider.ReasoningEffort;
import org.gephi.plugins.aiassistant.provider.ToolCall;

public final class OpenAIProvider implements ModelProvider {
    private final ProviderConfiguration configuration; private final HttpProviderSupport http;
    public OpenAIProvider(ProviderConfiguration configuration) { this.configuration = configuration; this.http = new HttpProviderSupport(configuration); }
    @Override public String id() { return "openai"; }
    @Override public ProviderCapabilities capabilities() { return ProviderCapabilities.standard(128_000); }
    public JsonObject mapRequest(ProviderRequest request) {
        JsonObject body = new JsonObject(); body.addProperty("model", request.model()); body.addProperty("stream", true); body.addProperty("store",true);body.addProperty("parallel_tool_calls",true); body.addProperty("max_output_tokens", request.maxOutputTokens());
        StringBuilder instructions=new StringBuilder();
        JsonArray input = new JsonArray();
        for (ChatMessage m : request.messages()) {
            if(m.role()==ChatMessage.Role.SYSTEM){if(!instructions.isEmpty())instructions.append("\n\n");instructions.append(m.content());continue;}
            if (m.role() == ChatMessage.Role.TOOL) { JsonObject item = new JsonObject(); item.addProperty("type", "function_call_output"); item.addProperty("call_id", m.toolCallId()); item.addProperty("output", m.content()); input.add(item); continue; }
            JsonObject item = new JsonObject(); item.addProperty("role", m.role().name().toLowerCase()); item.addProperty("content", m.content()); input.add(item);
            if (m.role() == ChatMessage.Role.ASSISTANT) for (ToolCall call : m.toolCalls()) { JsonObject c = new JsonObject(); c.addProperty("type", "function_call"); c.addProperty("call_id", call.id()); c.addProperty("name", call.name()); c.addProperty("arguments", call.arguments().toString()); input.add(c); }
        }
        body.addProperty("instructions",instructions.toString());body.add("input", input);if(!request.tools().isEmpty())body.add("tools", ProviderJson.openAiTools(request.tools()));
        if(request.previousResponseId()!=null&&!request.previousResponseId().isBlank())body.addProperty("previous_response_id",request.previousResponseId());
        if(request.promptCacheKey()!=null&&!request.promptCacheKey().isBlank())body.addProperty("prompt_cache_key",request.promptCacheKey());
        if(request.textVerbosity()!=null&&isGpt5(request.model())){JsonObject text=new JsonObject();text.addProperty("verbosity",request.textVerbosity());body.add("text",text);}
        if(request.reasoningEffort()!=null&&request.reasoningEffort()!=ReasoningEffort.AUTO&&supportsReasoning(request.model())){JsonObject reasoning=new JsonObject();reasoning.addProperty("effort",request.reasoningEffort().name().toLowerCase(java.util.Locale.ROOT));body.add("reasoning",reasoning);}
        return body;
    }
    @Override public ProviderResponse complete(ProviderRequest request, CancellationToken cancellation, ProviderStreamListener listener) {
        StringBuilder text = new StringBuilder(); Map<String, CallBuilder> calls = new LinkedHashMap<>(); String[] requestId = {null};ProviderUsage[] usage={ProviderUsage.EMPTY};
        Map<String,String> headers = new LinkedHashMap<>(); if (configuration.organization() != null && !configuration.organization().isBlank()) headers.put("OpenAI-Organization", configuration.organization()); if (configuration.project() != null && !configuration.project().isBlank()) headers.put("OpenAI-Project", configuration.project());
        http.stream("responses", mapRequest(request), headers, cancellation, (event, data) -> {
            String type = ProviderJson.string(data, "type"); if (type.isEmpty()) type = event;
            if (type.equals("response.created") && data.has("response")) requestId[0] = ProviderJson.string(data.getAsJsonObject("response"), "id");
            else if (type.equals("response.completed")&&data.has("response")){JsonObject response=data.getAsJsonObject("response");if(requestId[0]==null)requestId[0]=ProviderJson.string(response,"id");usage[0]=usage(response);}
            else if (type.equals("response.output_text.delta")) { String delta = ProviderJson.string(data, "delta"); text.append(delta); listener.onTextDelta(delta); }
            else if (type.equals("response.output_item.added") || type.equals("response.output_item.done")) {
                JsonObject item = data.has("item") ? data.getAsJsonObject("item") : null; if (item != null && "function_call".equals(ProviderJson.string(item, "type"))) { String key = ProviderJson.string(item, "id"); if (key.isEmpty()) key = ProviderJson.string(item, "call_id"); CallBuilder b = calls.computeIfAbsent(key, k -> new CallBuilder()); b.id = ProviderJson.string(item, "call_id"); b.name = ProviderJson.string(item, "name"); if (item.has("arguments")) { b.args.setLength(0); b.args.append(item.get("arguments").getAsString()); } }
            } else if (type.equals("response.function_call_arguments.delta")) { String key = ProviderJson.string(data, "item_id"); calls.computeIfAbsent(key, k -> new CallBuilder()).args.append(ProviderJson.string(data, "delta")); }
        });
        List<ToolCall> result = new ArrayList<>(); for (Map.Entry<String, CallBuilder> e : calls.entrySet()) { CallBuilder b = e.getValue(); String id = b.id == null || b.id.isBlank() ? e.getKey() : b.id; result.add(new ToolCall(id, b.name, ProviderJson.parseArguments(b.args.toString()))); }
        return new ProviderResponse(text.toString(), result, requestId[0],usage[0]);
    }
    private static ProviderUsage usage(JsonObject response){if(!response.has("usage")||!response.get("usage").isJsonObject())return ProviderUsage.EMPTY;JsonObject u=response.getAsJsonObject("usage");long input=number(u,"input_tokens"),output=number(u,"output_tokens"),cached=0,reasoning=0;if(u.has("input_tokens_details")&&u.get("input_tokens_details").isJsonObject())cached=number(u.getAsJsonObject("input_tokens_details"),"cached_tokens");if(u.has("output_tokens_details")&&u.get("output_tokens_details").isJsonObject())reasoning=number(u.getAsJsonObject("output_tokens_details"),"reasoning_tokens");return new ProviderUsage(input,output,cached,reasoning);}
    private static long number(JsonObject object,String name){return object.has(name)&&!object.get(name).isJsonNull()?object.get(name).getAsLong():0;}
    private static boolean isGpt5(String model){return model.toLowerCase(java.util.Locale.ROOT).startsWith("gpt-5");}
    private static boolean supportsReasoning(String model){String value=model.toLowerCase(java.util.Locale.ROOT);return value.startsWith("gpt-5")||value.matches("o[134].*");}
    private static final class CallBuilder { String id; String name; StringBuilder args = new StringBuilder(); }
}
