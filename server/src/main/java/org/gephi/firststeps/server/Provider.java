package org.gephi.firststeps.server;
import org.gephi.firststeps.*;
public interface Provider {
    record Decision(String intent,double confidence,double probability,Long inputTokens) {
        public Decision(String intent,double confidence,double probability){this(intent,confidence,probability,null);}
    }
    Decision decide(IntentProtocol.Request request) throws Exception;
    long reservation();
    boolean paidAdmissionSafe();
}
