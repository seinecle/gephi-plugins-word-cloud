package org.gephi.firststeps.server;

import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.concurrent.*;
import java.time.Clock;
import org.gephi.firststeps.*;

public final class IntentHttpServer implements AutoCloseable {
    private final HttpServer http;private final ThreadPoolExecutor executor;
    private final RateGate rates;private final RoutingService service;private final Workflow workflow;private final boolean trustedLoopbackProxy;private final Path killFile;
    public IntentHttpServer(int port,RoutingService service,Workflow workflow,Clock clock,boolean trustProxy,Path killFile)throws IOException {
        this.service=service;this.workflow=workflow;this.killFile=killFile;trustedLoopbackProxy=trustProxy;rates=new RateGate(clock);
        System.setProperty("sun.net.httpserver.maxReqTime","5");System.setProperty("sun.net.httpserver.maxRspTime","15");
        System.setProperty("sun.net.httpserver.maxIdleConnections","16");System.setProperty("sun.net.httpserver.maxConnections","32");
        http=HttpServer.create(new InetSocketAddress("127.0.0.1",port),8);
        executor=new ThreadPoolExecutor(4,4,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(4),r->{Thread t=new Thread(r,"intent-http");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
        http.setExecutor(executor);
        http.createContext("/health",e->{try{send(e,"GET".equals(e.getRequestMethod())?200:405,"{\"status\":\"ok\"}");}finally{e.close();}});
        http.createContext("/v1/intent",this::handle);
    }
    public void start(){http.start();}
    public int port(){return http.getAddress().getPort();}
    private String ip(HttpExchange e){
        String peer=e.getRemoteAddress().getAddress().getHostAddress();
        if(trustedLoopbackProxy && e.getRemoteAddress().getAddress().isLoopbackAddress()){
            String h=e.getRequestHeaders().getFirst("X-Real-IP");
            if(h!=null&&h.length()<=45&&h.matches("[0-9a-fA-F:.]+"))return h;
        }
        return peer;
    }
    private void handle(HttpExchange e)throws IOException{
        String id="";
        try {
            if(!e.getRequestURI().getPath().equals("/v1/intent")||e.getRequestURI().getQuery()!=null){error(e,404,id,"NOT_FOUND");return;}
            if(!e.getRequestMethod().equals("POST")){error(e,405,id,"METHOD_NOT_ALLOWED");return;}
            if(!rates.admit(ip(e))){e.getResponseHeaders().set("Retry-After","6");error(e,429,id,"RATE_LIMITED");return;}
            String type=e.getRequestHeaders().getFirst("Content-Type");
            if(type==null||!type.toLowerCase(java.util.Locale.ROOT).matches("application/json(?:;\\s*charset=utf-8)?")){error(e,415,id,"JSON_REQUIRED");return;}
            String length=e.getRequestHeaders().getFirst("Content-Length");
            if(length!=null&&Long.parseLong(length)>16384){error(e,413,id,"BODY_TOO_LARGE");return;}
            byte[] bytes=e.getRequestBody().readNBytes(16385);
            IntentProtocol.Request req=IntentProtocol.validate(IntentProtocol.strictJson(bytes,16384).getAsJsonObject(),workflow);id=req.requestId();
            service.enabled(killFile==null||!Files.exists(killFile));
            IntentProtocol.Response res=service.route(req);
            int code=switch(res.status()){case "OK","AMBIGUOUS"->200;case "ID_CONFLICT"->409;case "DAILY_BUDGET_EXHAUSTED"->429;default->503;};
            send(e,code,new Gson().toJson(res));
        } catch(Exception ex){
            // Only own bounded error codes, never exception text or upstream payloads.
            String code=ex instanceof IllegalArgumentException&&ex.getMessage()!=null&&ex.getMessage().matches("[A-Z_]{3,40}")?ex.getMessage():"INVALID_REQUEST";
            error(e,code.equals("BODY_TOO_LARGE")?413:400,id,code);
        }finally{e.close();}
    }
    private static void error(HttpExchange e,int status,String id,String code)throws IOException{send(e,status,new Gson().toJson(new IntentProtocol.Response(id,code,null,0,null)));}
    private static void send(HttpExchange e,int status,String json)throws IOException{
        byte[] body=json.getBytes(StandardCharsets.UTF_8);e.getResponseHeaders().set("Content-Type","application/json; charset=utf-8");e.getResponseHeaders().set("Cache-Control","no-store");e.getResponseHeaders().set("X-Content-Type-Options","nosniff");e.sendResponseHeaders(status,body.length);e.getResponseBody().write(body);
    }
    public void close(){http.stop(0);executor.shutdownNow();}
}
