package org.gephi.firststeps.server;
import com.google.gson.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.util.*;

class ConservativeTariffTest {
    @TempDir Path directory;
    static Clock clock(){return Clock.fixed(Instant.parse("2026-09-28T10:00:00Z"),ZoneOffset.UTC);}
    static IntentProtocol.Request request(){return new IntentProtocol.Request(UUID.randomUUID().toString(),"firststeps-1","start","en","My graph is already open",new JsonObject());}
    @Test void acceptedRealAdapterStopsAfter333AttemptsWithoutRefundOrDuplicateBilling()throws Exception{
        Workflow workflow=Workflow.load();var http=new JevAdapterTest.StubHttp(JevAdapterTest.valid(workflow));JevProvider provider=new JevProvider("FAKE-NOT-A-KEY",workflow,true,()->{},http);
        assertEquals(3_000_000L,provider.reservation());assertTrue(JevProvider.MAX_INPUT_TOKENS*42L<provider.reservation());
        try(BudgetLedger ledger=new BudgetLedger(directory,clock())){
            RoutingService service=new RoutingService(workflow,provider,ledger,new byte[32]);var first=request();assertEquals("OK",service.route(first).status());assertEquals("OK",service.route(first).status());assertEquals(1,http.calls);
            for(int i=1;i<333;i++)assertEquals("OK",service.route(request()).status());
            assertEquals(999_000_000L,ledger.usedToday());assertEquals(333,http.calls);assertEquals("DAILY_BUDGET_EXHAUSTED",service.route(request()).status());assertEquals(333,http.calls);
            assertEquals("OK",service.route(first).status());assertEquals(999_000_000L,ledger.usedToday());
            try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+directory.resolve("budget.sqlite"));Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT COUNT(*),MIN(input_tokens),MAX(input_tokens) FROM requests")){r.next();assertEquals(333,r.getInt(1));assertEquals(1000,r.getLong(2));assertEquals(1000,r.getLong(3));}
        }
    }
    @Test void upstreamErrorRetainsFullReservationAcrossRestart()throws Exception{
        Workflow w=Workflow.load();var http=new JevAdapterTest.StubHttp("redacted");http.status=429;var provider=new JevProvider("FAKE",w,true,()->{},http);var req=request();
        try(BudgetLedger ledger=new BudgetLedger(directory,clock())){assertEquals("UNAVAILABLE",new RoutingService(w,provider,ledger,new byte[32]).route(req).status());assertEquals(3_000_000L,ledger.usedToday());assertEquals(1,http.calls);}
        try(BudgetLedger ledger=new BudgetLedger(directory,clock())){assertEquals(3_000_000L,ledger.usedToday());assertEquals("UNAVAILABLE",new RoutingService(w,provider,ledger,new byte[32]).route(req).status());assertEquals(1,http.calls);}
    }
    @Test void existingLedgerMigrationPreservesChargesAndAddsOnlyBoundedUsageMetadata()throws Exception{
        Path database=directory.resolve("budget.sqlite");
        try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+database);Statement s=c.createStatement()){
            s.execute("CREATE TABLE requests(id TEXT PRIMARY KEY,fingerprint TEXT,day TEXT,units INTEGER,state TEXT,result TEXT,created TEXT)");s.execute("CREATE TABLE charges(id TEXT,day TEXT,units INTEGER,PRIMARY KEY(id,day))");
            s.execute("INSERT INTO requests VALUES('old-record','fingerprint','2026-09-28',200000000,'COMPLETED','{}','2026-09-28T10:00:00Z')");s.execute("INSERT INTO charges VALUES('old-record','2026-09-28',200000000)");
        }
        try(BudgetLedger ledger=new BudgetLedger(directory,clock())){assertEquals(200_000_000L,ledger.usedToday());assertEquals("ADMITTED",ledger.reserve("new-record","new-fingerprint",3_000_000L).status());assertTrue(ledger.dispatch("new-record"));ledger.finish("new-record","{}",false,123L);assertEquals(203_000_000L,ledger.usedToday());}
        try(BudgetLedger ledger=new BudgetLedger(directory,clock())){assertEquals(203_000_000L,ledger.usedToday());}
    }
}
