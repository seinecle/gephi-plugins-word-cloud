import com.google.gson.Gson;
import java.util.*;
import org.gephi.firststeps.*;
import org.gephi.plugins.aiassistant.firststeps.IntentClient;

/** Developer-only probe: actual plugin client, no credentials or provider bypass. */
public final class PaidSmokeProbe {
    public static void main(String[] args) throws Exception {
        if(args.length!=1||!args[0].equals("--accept-six-paid-attempts"))throw new IllegalArgumentException("Explicit paid smoke acceptance required");
        String[][] fixtures={
            {"fr","Mon réseau est déjà ouvert dans Gephi, je voudrais l'explorer.","explore"},
            {"en","I have a GEXF file and want to open it in Gephi.","open"},
            {"fr","Je n'ai pas encore de réseau, je veux en créer un.","create"},
            {"en","Please explain the choices, I am lost.","HELP"},
            {"en","Do not import or change anything.","NONE|AMBIGUOUS"},
            {"fr","Je veux soit importer un fichier, soit créer un réseau, je n'ai pas encore choisi.","AMBIGUOUS"}
        };
        Workflow workflow=Workflow.load();Gson gson=new Gson();
        for(int i=0;i<fixtures.length;i++){
            if(i>0)Thread.sleep(6500); // below per-IP admission rate; never retry
            var f=fixtures[i];
            var response=IntentClient.resolve("http://127.0.0.1:9065/v1/intent",workflow,"start",f[0],f[1]);
            String outcome=response.status().equals("OK")?response.intent():response.status();
            Map<String,Object> row=new LinkedHashMap<>();row.put("fixture",i+1);row.put("locale",f[0]);row.put("expected",f[2]);
            row.put("response",response);row.put("matches",Arrays.asList(f[2].split("\\|")).contains(outcome));
            System.out.println(gson.toJson(row));System.out.flush();
            if(!Set.of("OK","AMBIGUOUS").contains(response.status()))break;
        }
    }
}
