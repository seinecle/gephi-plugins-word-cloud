package org.gephi.firststeps.server;

import com.google.gson.*;
import java.time.*;
import java.util.concurrent.Semaphore;
import org.gephi.firststeps.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

public final class RoutingService {
    private final Workflow workflow;private final Provider provider;private final BudgetLedger ledger;private final byte[] fingerprintKey;
    private final Semaphore permits=new Semaphore(2);private final Gson gson=new Gson();private volatile boolean enabled=true;
    public RoutingService(Workflow workflow,Provider provider,BudgetLedger ledger,byte[] key){this.workflow=workflow;this.provider=provider;this.ledger=ledger;fingerprintKey=key.clone();}
    public void enabled(boolean enabled){this.enabled=enabled;}
    public IntentProtocol.Response route(IntentProtocol.Request r){
        if(!enabled||!provider.paidAdmissionSafe())return response(r,"CONFIGURATION_ERROR");
        if(!permits.tryAcquire())return response(r,"BUSY");
        boolean dispatched=false;
        try{
            // Canonical fingerprint excludes request ID and includes every approved field.
            Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(fingerprintKey,"HmacSHA256"));
            String canonical=gson.toJson(new IntentProtocol.Request("",r.workflowVersion(),r.stepId(),r.locale(),r.text(),r.context()));
            String hash=HexFormat.of().formatHex(mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8)));
            if(JevProvider.payload(workflow,r).toString().getBytes(StandardCharsets.UTF_8).length>24576)return response(r,"TEXT_BYTES_EXCEEDED");
            BudgetLedger.Admission admission=ledger.reserve(r.requestId(),hash,provider.reservation());
            if(admission.status().equals("CACHED"))return gson.fromJson(admission.result(),IntentProtocol.Response.class);
            if(!admission.status().equals("ADMITTED"))return new IntentProtocol.Response(r.requestId(),admission.status(),null,0,admission.status().equals("DAILY_BUDGET_EXHAUSTED")?ledger.resetAt():null);
            if(!ledger.dispatch(r.requestId())){IntentProtocol.Response res=response(r,"UNAVAILABLE");ledger.abandonUndispatched(r.requestId(),gson.toJson(res));return res;}
            dispatched=true;Provider.Decision decision=provider.decide(r);
            IntentProtocol.Response res=IntentProtocol.normalize(r.requestId(),workflow,r,decision.intent(),decision.confidence(),decision.probability());
            ledger.finish(r.requestId(),gson.toJson(res),false,decision.inputTokens());return res;
        }catch(Exception e){
            IntentProtocol.Response res=response(r,"UNAVAILABLE");
            if(dispatched)try{ledger.finish(r.requestId(),gson.toJson(res),true);}catch(Exception ignored){}
            return res;
        }finally{permits.release();}
    }
    private static IntentProtocol.Response response(IntentProtocol.Request r,String status){return new IntentProtocol.Response(r.requestId(),status,null,0,null);}
}
