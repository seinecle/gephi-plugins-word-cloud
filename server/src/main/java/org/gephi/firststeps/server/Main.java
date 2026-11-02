package org.gephi.firststeps.server;

import java.nio.file.*;
import java.time.Clock;
import java.util.Properties;
import java.security.SecureRandom;
import java.util.concurrent.CountDownLatch;
import org.gephi.firststeps.Workflow;

public final class Main {
    public static void main(String[] args)throws Exception{
        boolean fake=java.util.Arrays.asList(args).contains("--fake");
        Properties config=new Properties();String location=System.getProperty("routing.config","server/config.example.properties");
        if(Files.exists(Path.of(location)))try(var in=Files.newInputStream(Path.of(location))){config.load(in);}
        Path dir=Path.of(config.getProperty("runtime.directory","private/runtime/routing")).toAbsolutePath();
        BudgetLedger ledger=new BudgetLedger(dir,Clock.systemUTC());Workflow workflow=Workflow.load();
        Path fingerprint=dir.resolve("fingerprint.key");
        if(!Files.exists(fingerprint)){byte[] key=new byte[32];new SecureRandom().nextBytes(key);Files.write(fingerprint,key,StandardOpenOption.CREATE_NEW);Files.setPosixFilePermissions(fingerprint,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));}
        byte[] fingerprintKey=Files.readAllBytes(fingerprint);if(fingerprintKey.length!=32)throw new IllegalStateException("FINGERPRINT_KEY_INVALID");
        String credential=null;String property=config.getProperty("credential.property","");
        if(!fake&&!property.isBlank()){
            Path file=Path.of(config.getProperty("credential.file","/home/waouh/gephiassistant/private/private.properties"));
            Properties secrets=new Properties();try(var in=Files.newInputStream(file)){secrets.load(in);}credential=secrets.getProperty(property);
            if(credential==null)throw new IllegalStateException("CREDENTIAL_PROPERTY_ABSENT");secrets.clear();
        }
        String billingPolicy=config.getProperty("billing.policy","disabled");
        boolean tariffAccepted=JevProvider.POLICY.equals(billingPolicy);
        if(!billingPolicy.equals("disabled")&&!tariffAccepted)throw new IllegalStateException("UNKNOWN_BILLING_POLICY");
        Path killFile=dir.resolve("routing.disabled");
        Provider provider=fake?new FakeProvider():new JevProvider(credential,workflow,tariffAccepted,()->{
            try{Files.writeString(killFile,"BILLING_ASSUMPTION_CHANGED\n",StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);Files.setPosixFilePermissions(killFile,java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));}catch(Exception ignored){}
        });
        RoutingService service=new RoutingService(workflow,provider,ledger,fingerprintKey);
        IntentHttpServer http=new IntentHttpServer(Integer.parseInt(config.getProperty("port","9065")),service,workflow,Clock.systemUTC(),Boolean.parseBoolean(config.getProperty("proxy.trust.loopback","false")),dir.resolve("routing.disabled"));
        Runtime.getRuntime().addShutdownHook(new Thread(()->{http.close();try{ledger.close();}catch(Exception ignored){}}));
        http.start();System.out.println("Routing service listening on loopback; "+(fake?"FAKE diagnostic provider (no paid calls)":provider.paidAdmissionSafe()?"operator-accepted conservative tariff; USD .003 reserved per attempt, USD 1/day local cap":"paid routing disabled: missing policy or credential"));
        new CountDownLatch(1).await();
    }
}
