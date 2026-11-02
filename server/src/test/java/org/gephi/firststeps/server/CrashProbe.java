package org.gephi.firststeps.server;
import java.nio.file.Path;
import java.time.*;
/** Test-only hard JVM halt after durable dispatch ownership. Never distributed. */
public final class CrashProbe {
    public static void main(String[] args)throws Exception{
        BudgetLedger ledger=new BudgetLedger(Path.of(args[0]),Clock.fixed(Instant.parse("2026-09-28T10:00:00Z"),ZoneOffset.UTC));
        ledger.reserve("actual-crash-request-id","crash-fingerprint",300_000_000);
        if(!ledger.dispatch("actual-crash-request-id"))throw new AssertionError();
        Runtime.getRuntime().halt(17);
    }
}
