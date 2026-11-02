package org.gephi.firststeps.server;
import com.google.gson.*;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class LocalizationProtocolTest {
    @TempDir Path directory;
    @Test void fiveLocalesUseSharedLabelsAndTheSameBudgetGate()throws Exception{
        Workflow workflow=Workflow.load();var http=new JevAdapterTest.StubHttp(JevAdapterTest.valid(workflow));
        var provider=new JevProvider("FAKE-NOT-A-KEY",workflow,true,()->{},http);
        try(BudgetLedger ledger=new BudgetLedger(directory,Clock.fixed(Instant.parse("2026-09-28T10:00:00Z"),ZoneOffset.UTC))){
            RoutingService service=new RoutingService(workflow,provider,ledger,new byte[32]);
            for(String locale:Workflow.LANGUAGES){
                var raw=new IntentProtocol.Request(UUID.randomUUID().toString(),workflow.version(),"start",locale,"Explicit test input",new JsonObject());
                var request=IntentProtocol.validate(new Gson().toJsonTree(raw).getAsJsonObject(),workflow);
                var payload=JevProvider.payload(workflow,request);
                assertEquals(locale,payload.getAsJsonObject("state").get("locale").getAsString());
                var question=payload.getAsJsonObject("questions").getAsJsonObject("intent");
                assertTrue(question.get("instructions").getAsString().contains(workflow.step("start").copy(locale).title()));
                assertTrue(question.getAsJsonObject("criteria").get("explore").getAsString().contains(workflow.choice("start","explore").label(locale)));
                assertEquals("OK",service.route(request).status());
            }
            assertEquals(5,http.calls);assertEquals(15_000_000L,ledger.usedToday());
            var invalid=new IntentProtocol.Request(UUID.randomUUID().toString(),workflow.version(),"start","ru","test",new JsonObject());
            assertThrows(IllegalArgumentException.class,()->IntentProtocol.validate(new Gson().toJsonTree(invalid).getAsJsonObject(),workflow));
            assertEquals(5,http.calls);assertEquals(15_000_000L,ledger.usedToday());
        }
    }
}
