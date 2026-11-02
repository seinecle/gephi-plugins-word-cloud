package org.gephi.firststeps.server;

import com.google.gson.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.time.*;
import java.net.*;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;

class ServerTest {
    @TempDir Path dir;
    static final class FakeClock extends Clock {
        Instant time=Instant.parse("2026-09-28T10:00:00Z");ZoneId zone=ZoneOffset.UTC;
        public ZoneId getZone(){return zone;}public Clock withZone(ZoneId z){FakeClock copy=new FakeClock();copy.time=time;copy.zone=z;return copy;}public Instant instant(){return time;}
    }
    static IntentProtocol.Request request(String id,String text){return new IntentProtocol.Request(id,"firststeps-1","start","en",text,new JsonObject());}
    static String id(){return UUID.randomUUID().toString();}
    @Test void directBoundaryRejectsInputBeforeAnyCall()throws Exception{
        Workflow w=Workflow.load();JsonObject good=new Gson().toJsonTree(request(id(),"hello ".repeat(100))).getAsJsonObject();assertNotNull(IntentProtocol.validate(good,w));
        for(String invalid:List.of("hello ".repeat(101),"x".repeat(8193),"\u00a0 \n")){
            JsonObject bad=good.deepCopy();bad.addProperty("text",invalid);assertThrows(IllegalArgumentException.class,()->IntentProtocol.validate(bad,w));
        }
        for(String extra:List.of("model","questions","providerUrl","history","graph")){JsonObject bad=good.deepCopy();bad.addProperty(extra,"arbitrary");assertThrows(IllegalArgumentException.class,()->IntentProtocol.validate(bad,w));}
        JsonObject contextBad=good.deepCopy();contextBad.getAsJsonObject("context").addProperty("labels","secret");assertThrows(IllegalArgumentException.class,()->IntentProtocol.validate(contextBad,w));
        JsonObject bad=good.deepCopy();bad.addProperty("workflowVersion","wrong");JsonObject version=bad;assertThrows(IllegalArgumentException.class,()->IntentProtocol.validate(version,w));
        assertThrows(IllegalArgumentException.class,()->IntentProtocol.strictJson("{\"text\":\"one\",\"text\":\"two\"}".getBytes(),100));
        assertThrows(IllegalArgumentException.class,()->IntentProtocol.strictJson(new byte[]{(byte)0xff},100));
    }
    @Test void realJvmCrashKeepsDispatchChargeAndOwnership()throws Exception{
        String java=Path.of(System.getProperty("java.home"),"bin","java").toString();
        String cp=System.getProperty("surefire.test.class.path",System.getProperty("java.class.path"));
        Process child=new ProcessBuilder(java,"-cp",cp,CrashProbe.class.getName(),dir.toString()).redirectErrorStream(true).start();
        assertTrue(child.waitFor(15,TimeUnit.SECONDS));assertEquals(17,child.exitValue());
        try(BudgetLedger ledger=new BudgetLedger(dir,new FakeClock())){
            assertEquals(300_000_000,ledger.usedToday());assertFalse(ledger.dispatch("actual-crash-request-id"));
            assertEquals("IN_PROGRESS",ledger.reserve("actual-crash-request-id","crash-fingerprint",300_000_000).status());
        }
    }
    @Test void disconnectDoesNotRefundDispatchedCall()throws Exception{
        FakeClock clock=new FakeClock();Workflow w=Workflow.load();CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);
        Provider provider=new Provider(){public long reservation(){return 200_000_000;}public boolean paidAdmissionSafe(){return true;}public Decision decide(IntentProtocol.Request r)throws Exception{entered.countDown();release.await(5,TimeUnit.SECONDS);return new Decision("HELP",1,1);}};
        try(BudgetLedger ledger=new BudgetLedger(dir,clock);IntentHttpServer http=new IntentHttpServer(0,new RoutingService(w,provider,ledger,new byte[32]),w,clock,false,null)){
            http.start();byte[] body=new Gson().toJson(request(id(),"why")).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            try(var socket=new java.net.Socket("127.0.0.1",http.port())){
                String header="POST /v1/intent HTTP/1.1\r\nHost: localhost\r\nContent-Type: application/json\r\nContent-Length: "+body.length+"\r\n\r\n";
                socket.getOutputStream().write(header.getBytes(java.nio.charset.StandardCharsets.US_ASCII));socket.getOutputStream().write(body);socket.getOutputStream().flush();assertTrue(entered.await(3,TimeUnit.SECONDS));
            }
            release.countDown();for(int i=0;i<20&&ledger.usedToday()!=200_000_000;i++)Thread.sleep(50);assertEquals(200_000_000,ledger.usedToday());
        }finally{release.countDown();}
    }
    @Test void parallelLastFractionNeverExceedsCap()throws Exception{
        FakeClock clock=new FakeClock();try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            var pool=Executors.newFixedThreadPool(8);try{
                List<Future<BudgetLedger.Admission>> futures=new ArrayList<>();for(int i=0;i<16;i++)futures.add(pool.submit(()->ledger.reserve(id(),id(),250_000_000)));
                int admitted=0;for(var f:futures)if(f.get().status().equals("ADMITTED"))admitted++;
                assertEquals(4,admitted);assertEquals(BudgetLedger.CAP,ledger.usedToday());
                assertEquals("DAILY_BUDGET_EXHAUSTED",ledger.reserve(id(),id(),1).status());
            }finally{pool.shutdownNow();}
        }
    }
    @Test void durableIdsCrashAndUncertainCharges()throws Exception{
        FakeClock clock=new FakeClock();String dispatched=id(),pending=id();
        try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            assertEquals("ADMITTED",ledger.reserve(dispatched,"same",300_000_000).status());assertTrue(ledger.dispatch(dispatched));assertFalse(ledger.dispatch(dispatched));
            assertEquals("IN_PROGRESS",ledger.reserve(dispatched,"same",300_000_000).status());assertEquals("ID_CONFLICT",ledger.reserve(dispatched,"different",300_000_000).status());
            ledger.reserve(pending,"pending",200_000_000);assertEquals(500_000_000,ledger.usedToday());
            assertThrows(IllegalStateException.class,()->new BudgetLedger(dir,clock));
        }
        try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            assertEquals(500_000_000,ledger.usedToday());assertFalse(ledger.dispatch(dispatched));
            ledger.finish(dispatched,"safe-result",true);assertEquals("CACHED",ledger.reserve(dispatched,"same",300_000_000).status());
            clock.time=Instant.parse("2026-09-29T10:00:00Z");assertEquals(300_000_000,ledger.usedToday());
            assertTrue(ledger.dispatch(pending));assertEquals(500_000_000,ledger.usedToday());
        }
    }
    @Test void midnightRolloverAndDst()throws Exception{
        FakeClock clock=new FakeClock();clock.time=Instant.parse("2026-03-28T23:00:00Z");
        try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            assertEquals("2026-03-29",ledger.day());assertEquals("2026-03-29T22:00:00Z",ledger.resetAt()); // 23-hour day
            clock.time=Instant.parse("2026-10-24T22:00:00Z");assertEquals("2026-10-25T23:00:00Z",ledger.resetAt()); // 25-hour day
            clock.time=Instant.parse("2026-09-28T21:59:45Z");String x=id();ledger.reserve(x,"x",BudgetLedger.CAP);assertFalse(ledger.dispatch(x));ledger.abandonUndispatched(x,"unavailable");assertEquals(0,ledger.usedToday());
            clock.time=Instant.parse("2026-09-28T21:59:00Z");String y=id();ledger.reserve(y,"y",BudgetLedger.CAP);
            clock.time=Instant.parse("2026-09-28T22:00:00Z");assertTrue(ledger.dispatch(y));assertEquals(BudgetLedger.CAP,ledger.usedToday());
            clock.time=Instant.parse("2026-09-29T22:00:00Z");assertEquals(BudgetLedger.CAP,ledger.usedToday());assertEquals("DAILY_BUDGET_EXHAUSTED",ledger.reserve(id(),id(),1).status());
        }
    }
    @Test void integrationOutcomesIdempotencyTimeoutAndConfig()throws Exception{
        FakeClock clock=new FakeClock();Workflow w=Workflow.load();FakeProvider fake=new FakeProvider();
        try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            RoutingService s=new RoutingService(w,fake,ledger,new byte[32]);
            String x=id();var r=request(x,"My graph is already open");assertEquals("explore",s.route(r).intent());assertEquals("explore",s.route(r).intent());assertEquals(1,fake.calls.get());
            assertEquals("ID_CONFLICT",s.route(request(x,"a different file")).status());assertEquals(1,fake.calls.get());
            assertEquals("NONE",s.route(request(id(),"do not explore")).intent());
            assertEquals("AMBIGUOUS",s.route(request(id(),"explore or import")).status());
            assertEquals("UNAVAILABLE",s.route(request(id(),"malformed")).status());
            assertEquals("UNAVAILABLE",s.route(request(id(),"timeout")).status());assertEquals(BudgetLedger.CAP,ledger.usedToday());
            assertEquals("DAILY_BUDGET_EXHAUSTED",s.route(request(id(),"create")).status());assertEquals(5,fake.calls.get());
            RoutingService paid=new RoutingService(w,new JevProvider("FAKE-NOT-A-KEY",w),ledger,new byte[32]);assertEquals("CONFIGURATION_ERROR",paid.route(request(id(),"create")).status());
            s.enabled(false);assertEquals("CONFIGURATION_ERROR",s.route(request(id(),"create")).status());
        }
    }
    @Test void serverHttpAndNoBypass()throws Exception{
        FakeClock clock=new FakeClock();Workflow w=Workflow.load();FakeProvider fake=new FakeProvider();
        try(BudgetLedger ledger=new BudgetLedger(dir,clock);IntentHttpServer http=new IntentHttpServer(0,new RoutingService(w,fake,ledger,new byte[32]),w,clock,false,null)){
            http.start();HttpClient client=HttpClient.newHttpClient();String base="http://127.0.0.1:"+http.port();
            assertEquals(200,client.send(HttpRequest.newBuilder(URI.create(base+"/health")).GET().build(),HttpResponse.BodyHandlers.ofString()).statusCode());
            assertEquals(400,post(client,base,new Gson().toJson(request(id(),"x ".repeat(101)))).statusCode());assertEquals(0,fake.calls.get());
            clock.time=clock.time.plusSeconds(20);assertEquals(413,post(client,base," ".repeat(16385)).statusCode());assertEquals(0,fake.calls.get());
            clock.time=clock.time.plusSeconds(20);String result=post(client,base,new Gson().toJson(request(id(),"I already have a graph"))).body();assertTrue(result.contains("explore"));assertEquals(1,fake.calls.get());
            for(int i=0;i<4;i++)post(client,base,"{}");assertEquals(429,post(client,base,"{}").statusCode());assertEquals(1,fake.calls.get());
            // X-Real-IP does not evade limits when proxy trust is false.
            var req=HttpRequest.newBuilder(URI.create(base+"/v1/intent")).header("Content-Type","application/json").header("X-Real-IP","8.8.8.8").POST(HttpRequest.BodyPublishers.ofString("{}")).build();assertEquals(429,client.send(req,HttpResponse.BodyHandlers.ofString()).statusCode());
        }
    }
    static HttpResponse<String> post(HttpClient c,String base,String json)throws Exception{return c.send(HttpRequest.newBuilder(URI.create(base+"/v1/intent")).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build(),HttpResponse.BodyHandlers.ofString());}
    @Test void rateGateClockAndBoundedBurst(){FakeClock clock=new FakeClock();RateGate gate=new RateGate(clock);assertTrue(gate.admit("a"));assertTrue(gate.admit("a"));assertTrue(gate.admit("a"));assertFalse(gate.admit("a"));clock.time=clock.time.plusSeconds(6);assertTrue(gate.admit("a"));}
    @Test void ledgerFailureFailsClosed()throws Exception{
        FakeClock clock=new FakeClock();Workflow w=Workflow.load();FakeProvider fake=new FakeProvider();try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            Files.delete(dir.resolve("budget.sqlite"));Files.createDirectory(dir.resolve("budget.sqlite"));RoutingService s=new RoutingService(w,fake,ledger,new byte[32]);assertEquals("UNAVAILABLE",s.route(request(id(),"explore")).status());assertEquals(0,fake.calls.get());
        }
    }
    @Test void globalProviderConcurrencyLimited()throws Exception{
        FakeClock clock=new FakeClock();Workflow w=Workflow.load();CountDownLatch started=new CountDownLatch(2),release=new CountDownLatch(1);
        Provider provider=new Provider(){public long reservation(){return 1;}public boolean paidAdmissionSafe(){return true;}public Decision decide(IntentProtocol.Request r)throws Exception{started.countDown();release.await(5,TimeUnit.SECONDS);return new Decision("HELP",1,1);}};
        try(BudgetLedger ledger=new BudgetLedger(dir,clock)){
            RoutingService s=new RoutingService(w,provider,ledger,new byte[32]);var pool=Executors.newFixedThreadPool(2);
            try{var first=pool.submit(()->s.route(request(id(),"why")));var second=pool.submit(()->s.route(request(id(),"why")));assertTrue(started.await(3,TimeUnit.SECONDS));assertEquals("BUSY",s.route(request(id(),"why")).status());release.countDown();assertEquals("OK",first.get().status());assertEquals("OK",second.get().status());}finally{release.countDown();pool.shutdownNow();}
        }
    }
}
