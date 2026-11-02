package org.gephi.firststeps.server;
import com.sun.net.httpserver.HttpServer;
import org.gephi.firststeps.BoundedHttp;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;

class HttpBodyBoundaryTest {
    @Test void completeBodyIsCappedAndSlowBodyTimesOutAfterHeaders()throws Exception {
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),2);
        ExecutorService executor=Executors.newCachedThreadPool();server.setExecutor(executor);
        server.createContext("/small",e->{try{byte[] b="ok".getBytes();e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);}finally{e.close();}});
        server.createContext("/huge",e->{try{byte[] b=new byte[8192];e.sendResponseHeaders(200,b.length);e.getResponseBody().write(b);}finally{e.close();}});
        server.createContext("/slow",e->{try{e.sendResponseHeaders(200,10);e.getResponseBody().write(120);e.getResponseBody().flush();Thread.sleep(1000);e.getResponseBody().write(new byte[9]);}catch(Exception ignored){}finally{e.close();}});
        server.start();HttpClient client=HttpClient.newHttpClient();String root="http://127.0.0.1:"+server.getAddress().getPort();
        try{
            assertEquals("ok",new String(BoundedHttp.send(client,HttpRequest.newBuilder(URI.create(root+"/small")).build(),4096,Duration.ofSeconds(2)).body()));
            assertThrows(Exception.class,()->BoundedHttp.send(client,HttpRequest.newBuilder(URI.create(root+"/huge")).build(),4096,Duration.ofSeconds(2)));
            long start=System.nanoTime();assertThrows(TimeoutException.class,()->BoundedHttp.send(client,HttpRequest.newBuilder(URI.create(root+"/slow")).build(),4096,Duration.ofMillis(150)));
            assertTrue(System.nanoTime()-start<TimeUnit.SECONDS.toNanos(1));
        }finally{server.stop(0);executor.shutdownNow();}
    }
}
