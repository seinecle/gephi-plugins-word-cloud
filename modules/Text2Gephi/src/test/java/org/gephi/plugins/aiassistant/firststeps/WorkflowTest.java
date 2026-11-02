package org.gephi.plugins.aiassistant.firststeps;

import com.google.gson.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

class WorkflowTest {
    @Test void limits(){
        assertEquals(3,TextLimits.words("l'homme well-known\u00a0école"));
        assertEquals(3,TextLimits.words("a\u2007b\u202fc"));assertEquals(2,TextLimits.words("a\u0085b"));
        assertEquals(0,TextLimits.words(" \n\t\u00a0\u2003"));
        assertNull(TextLimits.error("word ".repeat(100)));assertEquals("WORD_LIMIT_EXCEEDED",TextLimits.error("word ".repeat(101)));
        assertEquals("TEXT_BYTES_EXCEEDED",TextLimits.error("é".repeat(4097)));
        assertEquals("EMPTY_TEXT",TextLimits.error(""));
    }
    @Test void allJourneysAreCuratedAndLocalized(){
        Workflow w=Workflow.load();assertEquals(3,w.step("start").choices().size());assertEquals(5,w.step("create").choices().size());
        assertTrue(w.mermaid().contains("start -->|\"explore / inspect\"| understand"));
        for(var step:w.steps()){assertNotNull(step.copy("fr"));assertNotNull(step.copy("en"));}
        assertFalse(w.step("layout").choices().stream().anyMatch(c->c.action()!=null&&c.action().equals("communities")));
        assertEquals("edges",w.choice("table","edges").id());
    }
    @Test void validatorRejectsStructuralErrors()throws Exception{
        JsonObject o=JsonParser.parseString(new String(Workflow.class.getResourceAsStream("/firststeps/workflow.json").readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject copy=o.deepCopy();copy.getAsJsonArray("steps").get(1).getAsJsonObject().addProperty("id","start");assertThrows(IllegalArgumentException.class,()->new Workflow(new Gson().fromJson(copy,Workflow.Definition.class)));
        for(String defect:List.of("target","action","locale","unreachable","cycle","deadend")){
            JsonObject broken=o.deepCopy();JsonArray steps=broken.getAsJsonArray("steps");JsonObject first=steps.get(0).getAsJsonObject(),choice=first.getAsJsonArray("choices").get(0).getAsJsonObject();
            switch(defect){
                case "target"->choice.addProperty("target","missing");case "action"->choice.addProperty("action","arbitrary");case "locale"->first.getAsJsonObject("content").remove("fr");
                case "cycle"->first.addProperty("automatic","start");
                case "unreachable"->{JsonObject node=steps.get(1).deepCopy().getAsJsonObject();node.addProperty("id","orphan");steps.add(node);}
                case "deadend"->{first.add("choices",new JsonArray());first.addProperty("terminal",false);}
            }
            assertThrows(IllegalArgumentException.class,()->new Workflow(new Gson().fromJson(broken,Workflow.Definition.class)),defect);
        }
    }
    @Test void backAndRestoreNeverReplay(){
        Session s=new Session("layout");assertTrue(s.begin("layout"));assertFalse(s.begin("layout"));s.end("layout","completed");s.go("sizes");s.back();assertEquals("layout",s.step());assertFalse(s.begin("layout"));
        s.allowRepeat("layout");assertTrue(s.begin("layout"));s.end("layout","cancelled");s.restoreOperation("degree","running");assertEquals("interrupted",s.operations().get("degree"));assertFalse(s.running());
    }
    @Test void exactFixtureAndRetainedWeights()throws Exception{
        JsonObject fixture=JsonParser.parseString(new String(getClass().getResourceAsStream("/firststeps/lesmis.json").readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals(77,fixture.getAsJsonArray("nodes").size());assertEquals(254,fixture.getAsJsonArray("edges").size());Set<String> nodes=new HashSet<>();fixture.getAsJsonArray("nodes").forEach(n->nodes.add(n.getAsString()));Set<String> edges=new HashSet<>();
        for(JsonElement e:fixture.getAsJsonArray("edges")){JsonObject edge=e.getAsJsonObject();assertTrue(nodes.contains(edge.get("source").getAsString()));assertTrue(nodes.contains(edge.get("target").getAsString()));assertTrue(edge.get("weight").getAsInt()>0);assertTrue(edges.add(edge.get("source").getAsString()+":"+edge.get("target").getAsString()));}
        assertNotNull(getClass().getResourceAsStream("/firststeps/NETWORKX-LICENSE.txt"));
    }
    @Test void catalogUsesVerifiedApprovedResources(){
        Workflow w=Workflow.load();ResourceCatalog catalog=ResourceCatalog.load(w);assertEquals("2026-09-28",catalog.get("gaze").verified());
        assertTrue(catalog.get("similarity").purpose().contains("sharing attributes"));assertThrows(IllegalArgumentException.class,()->catalog.get("arbitrary"));
    }
    @Test void clientCannotUseArbitraryProviderOrHttpRemote(){
        assertEquals("https://nocodefunctions.com/v1/intent",IntentClient.endpoint(IntentClient.DEFAULT_ENDPOINT).toString());
        assertThrows(IllegalArgumentException.class,()->IntentClient.endpoint("http://example.org/v1/intent"));assertThrows(IllegalArgumentException.class,()->IntentClient.endpoint("https://user:pass@example.org/v1/intent"));
        assertThrows(IllegalArgumentException.class,()->IntentClient.endpoint("https://example.org/chat"));assertDoesNotThrow(()->IntentClient.endpoint("https://example.org/v1/intent"));
    }
    @Test void proxyRateLimitWithoutIdIsSafeAndActionWithoutMatchingIdIsRejected()throws Exception{
        var http=com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1",0),0);
        var action=new java.util.concurrent.atomic.AtomicBoolean();
        http.createContext("/v1/intent",e->{try{e.getRequestBody().readAllBytes();byte[] body=(action.get()?"{\"requestId\":\"\",\"status\":\"OK\",\"intent\":\"explore\",\"confidence\":1}":"{\"requestId\":\"\",\"status\":\"RATE_LIMITED\",\"confidence\":0}").getBytes(StandardCharsets.UTF_8);e.sendResponseHeaders(action.get()?200:429,body.length);e.getResponseBody().write(body);}finally{e.close();}});
        http.start();try{
            String url="http://127.0.0.1:"+http.getAddress().getPort()+"/v1/intent";
            var result=IntentClient.resolve(url,Workflow.load(),"start","en","My graph is open");
            assertEquals("RATE_LIMITED",result.status());assertNull(result.intent());assertFalse(result.requestId().isBlank());
            action.set(true);assertThrows(Exception.class,()->IntentClient.resolve(url,Workflow.load(),"start","en","My graph is open"));
        }finally{http.stop(0);}
    }
}
