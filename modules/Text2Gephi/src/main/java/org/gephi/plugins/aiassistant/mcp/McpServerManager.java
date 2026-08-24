package org.gephi.plugins.aiassistant.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.safety.ConfirmationService;
import org.gephi.plugins.aiassistant.safety.SecretStore;
import org.gephi.plugins.aiassistant.safety.UndoService;
import org.gephi.plugins.aiassistant.tool.GephiTool;
import org.gephi.plugins.aiassistant.tool.ToolContext;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;

public final class McpServerManager implements AutoCloseable {
    private static final Logger LOG=Logger.getLogger(McpServerManager.class.getName());private static final String TOKEN_ID="mcp.bearer";private static final int MAX_BODY=1_048_576;
    private final ToolRegistry registry;private final ConfirmationService confirmations;private final UndoService undo;private final SecretStore secrets;private final boolean autoSnapshot;private final boolean externalConfirmations;private final McpToolAdapter adapter=new McpToolAdapter();private HttpServer server;private ExecutorService executor;private int port;
    public McpServerManager(ToolRegistry registry,ConfirmationService confirmations,UndoService undo,SecretStore secrets,boolean autoSnapshot,boolean externalConfirmations){this.registry=registry;this.confirmations=confirmations;this.undo=undo;this.secrets=secrets;this.autoSnapshot=autoSnapshot;this.externalConfirmations=externalConfirmations;}
    public synchronized void start(int requestedPort)throws IOException{if(server!=null)return;HttpServer created=HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"),requestedPort),0);ExecutorService pool=Executors.newFixedThreadPool(4,r->{Thread t=new Thread(r,"text2gephi-mcp");t.setDaemon(true);return t;});created.setExecutor(pool);created.createContext("/health",this::health);created.createContext("/mcp",this::mcp);ensureToken();created.start();server=created;executor=pool;port=created.getAddress().getPort();LOG.log(Level.INFO,"Text to Gephi MCP server started on 127.0.0.1:{0}",port);}
    public synchronized void stop(){HttpServer s=server;server=null;if(s!=null)s.stop(1);ExecutorService e=executor;executor=null;if(e!=null){e.shutdownNow();try{e.awaitTermination(3,TimeUnit.SECONDS);}catch(InterruptedException x){Thread.currentThread().interrupt();}}}
    public synchronized boolean isRunning(){return server!=null;}public synchronized int port(){return port;}public synchronized String url(){return"http://127.0.0.1:"+port+"/mcp";}
    public char[] token(){return ensureToken();}
    public synchronized char[] regenerateToken(){byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);char[] token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes).toCharArray();Arrays.fill(bytes,(byte)0);secrets.save(TOKEN_ID,token,"Text to Gephi local MCP bearer token");return token;}
    private char[] ensureToken(){return secrets.read(TOKEN_ID).orElseGet(this::regenerateToken);}
    private void health(HttpExchange x)throws IOException{if(!McpSecurity.isLoopbackHost(x.getRequestHeaders().getFirst("Host"))){send(x,403,error(null,-32001,"Forbidden host"));return;}JsonObject o=new JsonObject();o.addProperty("status","ok");o.addProperty("service","text2gephi-mcp");o.addProperty("tools",registry.availableDefinitions().size());send(x,200,o);}
    private void mcp(HttpExchange x)throws IOException{if(!x.getRequestMethod().equals("POST")){send(x,405,error(null,-32600,"POST required"));return;}if(!McpSecurity.isLoopbackHost(x.getRequestHeaders().getFirst("Host"))){send(x,403,error(null,-32001,"Forbidden host"));return;}char[] token=ensureToken();boolean authorized;try{authorized=McpSecurity.authorized(x.getRequestHeaders().getFirst("Authorization"),token);}finally{Arrays.fill(token,'\0');}if(!authorized){send(x,401,error(null,-32002,"Unauthorized"));return;}byte[] body=x.getRequestBody().readNBytes(MAX_BODY+1);if(body.length>MAX_BODY){send(x,413,error(null,-32600,"Request too large"));return;}JsonObject request;try{request=JsonParser.parseString(new String(body,StandardCharsets.UTF_8)).getAsJsonObject();}catch(RuntimeException e){send(x,400,error(null,-32700,"Parse error"));return;}JsonElement id=request.get("id");String method=request.has("method")?request.get("method").getAsString():"";if(id==null||id.isJsonNull()){x.sendResponseHeaders(202,-1);x.close();return;}try{JsonElement result=switch(method){case"initialize"->initialize();case"ping"->new JsonObject();case"tools/list"->tools();case"tools/call"->call(request.has("params")?request.getAsJsonObject("params"):new JsonObject());default->null;};if(result==null)send(x,200,error(id,-32601,"Method not found"));else send(x,200,result(id,result));}catch(Exception e){LOG.log(Level.WARNING,"MCP request failed",e);send(x,200,error(id,-32603,"Internal error: "+safe(e)));}}
    private JsonObject initialize(){JsonObject r=new JsonObject();r.addProperty("protocolVersion","2025-06-18");JsonObject capabilities=new JsonObject();capabilities.add("tools",new JsonObject());r.add("capabilities",capabilities);JsonObject info=new JsonObject();info.addProperty("name","text2gephi");info.addProperty("title","Text to Gephi");info.addProperty("version","0.1.10");r.add("serverInfo",info);r.addProperty("instructions","Controls the current Gephi instance. Destructive and file operations require confirmation in the Text to Gephi panel.");return r;}
    private JsonObject tools(){JsonArray list=new JsonArray();registry.availableDefinitions().forEach(d->list.add(adapter.toMcp(d)));JsonObject r=new JsonObject();r.add("tools",list);return r;}
    private JsonObject call(JsonObject params)throws Exception{String name=params.has("name")?params.get("name").getAsString():"";JsonObject args=params.has("arguments")&&params.get("arguments").isJsonObject()?params.getAsJsonObject("arguments"):new JsonObject();GephiTool tool=registry.find(name);ToolResult result;if(tool==null||!tool.isAvailable())result=ToolResult.failed("Unknown or unavailable tool: "+name);else{ToolRisk risk=tool.definition().risk();if(risk!=ToolRisk.READ_ONLY&&risk!=ToolRisk.REVERSIBLE){boolean accepted=false;if(externalConfirmations&&confirmations!=null)try{accepted=confirmations.confirm(new ConfirmationService.Request("mcp-"+System.nanoTime(),tool.definition(),args,target(args),risk==ToolRisk.DESTRUCTIVE&&undo.available()),Duration.ofMinutes(5)).get(5,TimeUnit.MINUTES);}catch(Exception ignored){}if(!accepted)result=ToolResult.refused(externalConfirmations?"External action was not confirmed in Gephi":"External confirmations are disabled in Text to Gephi settings");else{if(autoSnapshot&&risk==ToolRisk.DESTRUCTIVE&&!name.equals("undo_last_destructive_action"))undo.snapshot(name);result=registry.execute(name,args,new ToolContext(new CancellationToken(),confirmations,undo,true));}}else result=registry.execute(name,args,new ToolContext(new CancellationToken(),confirmations,undo,true));}JsonObject r=new JsonObject();JsonArray content=new JsonArray();JsonObject text=new JsonObject();text.addProperty("type","text");text.addProperty("text",result.toJson().toString());content.add(text);r.add("content",content);r.add("structuredContent",result.toJson());r.addProperty("isError",result.status()!=ToolResult.Status.SUCCESS);return r;}
    private static String target(JsonObject a){for(String k:new String[]{"path","workspace_id","id","name"})if(a.has(k))return a.get(k).getAsString();return"current workspace";}
    private static JsonObject result(JsonElement id,JsonElement result){JsonObject o=new JsonObject();o.addProperty("jsonrpc","2.0");o.add("id",id.deepCopy());o.add("result",result);return o;}
    private static JsonObject error(JsonElement id,int code,String message){JsonObject o=new JsonObject();o.addProperty("jsonrpc","2.0");o.add("id",id==null?com.google.gson.JsonNull.INSTANCE:id.deepCopy());JsonObject e=new JsonObject();e.addProperty("code",code);e.addProperty("message",message);o.add("error",e);return o;}
    private static String safe(Exception e){String m=e.getMessage();return m==null?e.getClass().getSimpleName():m.replaceAll("(?i)(bearer|token|api[_-]?key)\\s*[:=]?\\s*[^\\s,]+","$1 [redacted]");}
    private static void send(HttpExchange x,int status,JsonObject body)throws IOException{byte[] bytes=body.toString().getBytes(StandardCharsets.UTF_8);x.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");x.getResponseHeaders().set("Cache-Control","no-store");x.sendResponseHeaders(status,bytes.length);try(var out=x.getResponseBody()){out.write(bytes);}finally{x.close();}}
    @Override public void close(){stop();}
}
