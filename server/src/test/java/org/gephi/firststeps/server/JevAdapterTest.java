package org.gephi.firststeps.server;
import com.google.gson.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import java.net.*;
import java.net.http.*;
import java.io.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;

class JevAdapterTest {
    static final class StubHttp extends HttpClient {
        int calls,status=200;String body;HttpRequest request;
        StubHttp(String body){this.body=body;}
        public Optional<java.net.CookieHandler> cookieHandler(){return Optional.empty();}
        public Optional<Duration> connectTimeout(){return Optional.of(Duration.ofSeconds(3));}
        public Redirect followRedirects(){return Redirect.NEVER;}public Optional<ProxySelector> proxy(){return Optional.empty();}
        public SSLContext sslContext(){try{return SSLContext.getDefault();}catch(Exception e){throw new RuntimeException(e);}}
        public SSLParameters sslParameters(){return new SSLParameters();}public Optional<Authenticator> authenticator(){return Optional.empty();}
        public Version version(){return Version.HTTP_1_1;}public Optional<Executor> executor(){return Optional.empty();}
        @SuppressWarnings("unchecked") public <T> HttpResponse<T> send(HttpRequest r,HttpResponse.BodyHandler<T> h){
            calls++;request=r;return (HttpResponse<T>)new HttpResponse<byte[]>(){
                public int statusCode(){return status;}public HttpRequest request(){return r;}public Optional<HttpResponse<byte[]>> previousResponse(){return Optional.empty();}
                public HttpHeaders headers(){return HttpHeaders.of(Map.of("Retry-After",List.of("60")),(a,b)->true);}public byte[] body(){return body.getBytes(java.nio.charset.StandardCharsets.UTF_8);}
                public Optional<SSLSession> sslSession(){return Optional.empty();}public URI uri(){return r.uri();}public Version version(){return Version.HTTP_1_1;}
            };
        }
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r,HttpResponse.BodyHandler<T> h){return CompletableFuture.completedFuture(send(r,h));}
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest r,HttpResponse.BodyHandler<T> h,HttpResponse.PushPromiseHandler<T> p){throw new UnsupportedOperationException();}
    }
    static IntentProtocol.Request request(){return new IntentProtocol.Request(UUID.randomUUID().toString(),"firststeps-1","start","fr","Mon réseau est déjà ouvert",new JsonObject());}
    static String valid(Workflow w){
        JsonObject probabilities=new JsonObject();w.intents("start").forEach(i->probabilities.addProperty(i,i.equals("explore")?1:0));JsonObject choice=new JsonObject();choice.addProperty("type","choice");choice.addProperty("choice","explore");choice.addProperty("confidence",1);choice.add("probabilities",probabilities);
        JsonObject answers=new JsonObject();answers.add("intent",choice);JsonObject body=new JsonObject();body.addProperty("model","jev-1.13.0");body.add("answers",answers);body.add("usage",JsonParser.parseString("{\"input_tokens\":1000,\"output_tokens\":20}"));return body.toString();
    }
    @Test void realAdapterRequiresExplicitOperatorPolicyAndUsesVerifiedChoiceContract()throws Exception{
        Workflow w=Workflow.load();StubHttp http=new StubHttp(valid(w));JevProvider disabled=new JevProvider("FAKE-NOT-A-REAL-KEY",w,http);assertFalse(disabled.paidAdmissionSafe());assertThrows(IllegalStateException.class,disabled::reservation);assertThrows(IllegalStateException.class,()->disabled.decide(request()));assertEquals(0,http.calls);
        JevProvider p=new JevProvider("FAKE-NOT-A-REAL-KEY",w,true,()->{},http);assertTrue(p.paidAdmissionSafe());assertEquals(3_000_000L,p.reservation());
        Provider.Decision d=p.decide(request());assertEquals("explore",d.intent());assertEquals(1000L,d.inputTokens());assertEquals(1,http.calls);assertEquals(URI.create("https://api.typesafe.ai/v1/systemone"),http.request.uri());assertEquals("Bearer FAKE-NOT-A-REAL-KEY",http.request.headers().firstValue("Authorization").orElseThrow());
        JsonObject payload=JevProvider.payload(w,request());assertEquals("jev-1.13.0",payload.get("model").getAsString());assertEquals("choice",payload.getAsJsonObject("questions").getAsJsonObject("intent").get("type").getAsString());assertEquals(w.intents("start"),payload.getAsJsonObject("questions").getAsJsonObject("intent").getAsJsonObject("criteria").keySet());assertFalse(payload.toString().contains("graphLabels"));
    }
    @Test void authRateErrorsMalformedAndModelChangesNeverRetry()throws Exception{
        Workflow w=Workflow.load();for(int status:List.of(401,429,529)){
            StubHttp http=new StubHttp("private-upstream-error-not-returned");http.status=status;JevProvider p=new JevProvider("FAKE",w,true,()->{},http);Exception e=assertThrows(Exception.class,()->p.decide(request()));assertEquals("UPSTREAM_UNAVAILABLE",e.getMessage());assertEquals(1,http.calls);
        }
        for(String body:List.of("{}",valid(w).replace("jev-1.13.0","other-model"),valid(w).replace("\"choice\":\"explore\"","\"choice\":\"arbitrary\""),valid(w).replace("\"confidence\":1","\"confidence\":\"1\""))){
            StubHttp http=new StubHttp(body);assertThrows(Exception.class,()->new JevProvider("FAKE",w,true,()->{},http).decide(request()));assertEquals(1,http.calls);
        }
    }
    @Test void usageAnomaliesHaltAdmissionAndSignalOperatorKillSwitch()throws Exception{
        Workflow w=Workflow.load();for(String suffix:List.of("null","{}","{\"input_tokens\":\"1000\"}","{\"input_tokens\":65537}","{\"input_tokens\":-1}","{\"input_tokens\":1.5}")){
            JsonObject answer=JsonParser.parseString(valid(w)).getAsJsonObject();answer.add("usage",JsonParser.parseString(suffix));StubHttp http=new StubHttp(answer.toString());java.util.concurrent.atomic.AtomicInteger alarms=new java.util.concurrent.atomic.AtomicInteger();JevProvider p=new JevProvider("FAKE",w,true,alarms::incrementAndGet,http);
            assertThrows(Exception.class,()->p.decide(request()));assertEquals(1,http.calls);assertEquals(1,alarms.get());assertFalse(p.paidAdmissionSafe());assertThrows(Exception.class,()->p.decide(request()));assertEquals(1,http.calls);
        }
        StubHttp http=new StubHttp(valid(w).replace("jev-1.13.0","new-model"));java.util.concurrent.atomic.AtomicInteger alarms=new java.util.concurrent.atomic.AtomicInteger();JevProvider p=new JevProvider("FAKE",w,true,alarms::incrementAndGet,http);assertThrows(Exception.class,()->p.decide(request()));assertEquals(1,alarms.get());assertFalse(p.paidAdmissionSafe());
    }

}
