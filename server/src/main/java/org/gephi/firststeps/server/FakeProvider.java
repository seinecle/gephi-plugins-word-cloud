package org.gephi.firststeps.server;
import org.gephi.firststeps.*;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
/** Local diagnostic only; not presented as measured JEV accuracy. */
public final class FakeProvider implements Provider {
    public final AtomicInteger calls=new AtomicInteger();
    public long reservation(){return 200_000_000L;}
    public boolean paidAdmissionSafe(){return true;}
    public Decision decide(IntentProtocol.Request r){
        calls.incrementAndGet();String t=r.text().toLowerCase(Locale.ROOT);
        if(t.contains("timeout"))throw new IllegalStateException("simulated ambiguous dispatch");
        if(t.contains("malformed"))return new Decision("arbitrary_tool",1,1);
        if(t.contains(" or ")||t.contains(" ou ")||t.contains(" if ")||t.contains(" si "))return new Decision("AMBIGUOUS",.99,.99);
        if(t.contains("not ")||t.contains("don't")||t.contains(" ne ")||t.startsWith("ne ")||t.contains("pas "))return new Decision("NONE",.99,.99);
        if(t.contains("why")||t.contains("pourquoi")||t.contains("perdu")||t.contains("lost"))return new Decision("HELP",.99,.99);
        if(t.contains("start")||t.contains("début"))return new Decision("START",.99,.99);
        if(t.contains("back")||t.contains("retour"))return new Decision("BACK",.99,.99);
        if(r.stepId().equals("start")) {
            if(t.contains("already")||t.contains("déjà")||t.contains("explor"))return new Decision("explore",.99,.99);
            if(t.contains("file")||t.contains("fichier"))return new Decision("open",.99,.99);
            if(t.contains("creat")||t.contains("créer"))return new Decision("create",.99,.99);
        }
        return new Decision("OUT_OF_SCOPE",.99,.99);
    }
}
