package org.gephi.plugins.aiassistant;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.gephi.plugins.aiassistant.agent.AgentEngine;
import org.gephi.plugins.aiassistant.agent.AgentEvent;
import org.gephi.plugins.aiassistant.agent.AgentSession;
import org.gephi.plugins.aiassistant.agent.ConversationStore;
import org.gephi.plugins.aiassistant.agent.Conversation;
import org.gephi.plugins.aiassistant.agent.GraphContextBuilder;
import org.gephi.plugins.aiassistant.agent.SystemPromptFactory;
import org.gephi.plugins.aiassistant.mcp.McpServerManager;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.gephi.plugins.aiassistant.provider.ModelProvider;
import org.gephi.plugins.aiassistant.provider.ProviderConfiguration;
import org.gephi.plugins.aiassistant.provider.ProviderFactory;
import org.gephi.plugins.aiassistant.provider.ProviderRequest;
import org.gephi.plugins.aiassistant.safety.NetBeansSecretStore;
import org.gephi.plugins.aiassistant.safety.SecretStore;
import org.gephi.plugins.aiassistant.safety.SwingConfirmationService;
import org.gephi.plugins.aiassistant.safety.WorkspaceUndoService;
import org.gephi.plugins.aiassistant.tool.handlers.ToolRuntime;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.gephi.project.api.WorkspaceListener;
import org.openide.util.Lookup;

public final class AssistantApplication implements AutoCloseable {
    private static AssistantApplication instance;
    public static synchronized AssistantApplication getDefault(){if(instance==null)instance=new AssistantApplication();return instance;}
    private final AssistantSettings settings=new AssistantSettings();private final SecretStore secrets=new NetBeansSecretStore();private final SwingConfirmationService confirmations=new SwingConfirmationService();private final ConversationStore conversations=new ConversationStore();private WorkspaceUndoService undo;private ToolRuntime tools;private McpServerManager mcp;private AgentEngine engine;private ProviderConfiguration activeConfiguration;private final ExecutorService connections=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"text2gephi-connection-test");t.setDaemon(true);return t;});private volatile AgentSession lastSession;private final ProjectController observedProjects;private final WorkspaceListener cleanupListener=new WorkspaceListener(){public void initialize(Workspace workspace){}public void select(Workspace workspace){}public void unselect(Workspace workspace){}public void close(Workspace workspace){workspaceClosed(workspace);}public void disable(){}};
    private AssistantApplication(){rebuildTools();observedProjects=Lookup.getDefault().lookup(ProjectController.class);if(observedProjects!=null)observedProjects.addWorkspaceListener(cleanupListener);}
    public AssistantSettings settings(){return settings;}public SecretStore secrets(){return secrets;}public SwingConfirmationService confirmations(){return confirmations;}public ToolRuntime tools(){return tools;}public McpServerManager mcp(){return mcp;}
    public boolean isBusy(){AgentSession session=lastSession;return session!=null&&session.isBusy();}
    private synchronized void rebuildTools(){if(mcp!=null)mcp.stop();if(tools!=null)tools.close();undo=new WorkspaceUndoService(settings.snapshotElementLimit());tools=new ToolRuntime(settings.maxResultCharacters(),undo);mcp=new McpServerManager(tools.registry(),confirmations,undo,secrets,settings.autoSnapshot(),settings.externalConfirmations());if(settings.mcpEnabled())try{mcp.start(settings.mcpPort());}catch(IOException ignored){}}
    public synchronized void applySettings(){if(isBusy())throw new IllegalStateException("Stop the active request before applying settings");closeEngine();rebuildTools();}
    public CompletableFuture<String> send(String prompt,Consumer<AgentEvent> listener){String key=workspaceKey();AgentSession session=conversations.forWorkspace(key);lastSession=session;try{return engine().submit(session,prompt,listener);}catch(RuntimeException e){return CompletableFuture.failedFuture(e);}}
    private synchronized AgentEngine engine(){if(engine!=null)return engine;char[] secret=secrets.read(settings.secretId()).orElseGet(()->new char[0]);try{if(settings.provider()!=ProviderConfiguration.Kind.OPENAI_COMPATIBLE&&secret.length==0)throw new IllegalStateException("Save an API key in Settings first");activeConfiguration=new ProviderConfiguration(settings.provider(),settings.baseUri(),settings.model(),secret,Duration.ofSeconds(settings.timeoutSeconds()),settings.organization(),settings.project());}finally{Arrays.fill(secret,'\0');}ModelProvider provider=ProviderFactory.create(activeConfiguration);ExecutorService executor=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"text2gephi-agent");t.setDaemon(true);return t;});engine=new AgentEngine(provider,settings.model(),tools.registry(),confirmations,undo,new GraphContextBuilder(30,8000,settings.maxSampleNodes(),settings.maxSampleEdges()),new SystemPromptFactory(),executor,settings.maxCycles(),Duration.ofMinutes(5),settings.autoSnapshot(),settings.responseVerbosity(),settings.reasoningEffort());return engine;}
    private synchronized void closeEngine(){if(engine!=null){engine.close();engine=null;}if(activeConfiguration!=null){activeConfiguration.close();activeConfiguration=null;}}
    public void stop(){AgentSession s=lastSession;if(s!=null)s.cancel();}
    public void newConversation(){conversations.forWorkspace(workspaceKey()).newConversation();}
    public Conversation currentConversation(){return conversations.forWorkspace(workspaceKey()).conversation();}
    public void workspaceClosed(Workspace workspace){if(workspace!=null)conversations.removeWorkspace(String.valueOf(workspace.getId()));}
    public CompletableFuture<String> testConnection(char[] supplied){char[] key=supplied==null?secrets.read(settings.secretId()).orElseGet(()->new char[0]):supplied.clone();return CompletableFuture.supplyAsync(()->{ProviderConfiguration config=new ProviderConfiguration(settings.provider(),settings.baseUri(),settings.model(),key,Duration.ofSeconds(Math.min(30,settings.timeoutSeconds())),settings.organization(),settings.project());Arrays.fill(key,'\0');try{ModelProvider p=ProviderFactory.create(config);var response=p.complete(new ProviderRequest(settings.model(),java.util.List.of(ChatMessage.system("Connection test. Do not call tools."),ChatMessage.user("Reply with OK.")),java.util.List.of(),32),new CancellationToken(),d->{});return response.text().isBlank()?"Connected":response.text();}finally{config.close();}},connections);}
    private static String workspaceKey(){ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);Workspace w=pc==null?null:pc.getCurrentWorkspace();return w==null?"no-workspace":String.valueOf(w.getId());}
    @Override public synchronized void close(){if(lastSession!=null)lastSession.cancel();if(observedProjects!=null)observedProjects.removeWorkspaceListener(cleanupListener);closeEngine();if(mcp!=null)mcp.close();if(tools!=null)tools.close();connections.shutdownNow();instance=null;}
}
