import com.google.gson.Gson;
import org.gephi.firststeps.Workflow;
import org.gephi.plugins.aiassistant.firststeps.IntentClient;

/** One paid request maximum, through the shipped plugin client and public TLS. */
public final class PublicDeploymentProbe {
    public static void main(String[] args)throws Exception{
        if(args.length!=1||!args[0].equals("--accept-one-paid-attempt"))throw new IllegalArgumentException("Explicit acceptance required");
        var response=IntentClient.resolve(IntentClient.DEFAULT_ENDPOINT,Workflow.load(),"start","fr","Mon réseau est déjà ouvert dans Gephi, je voudrais l'explorer.");
        System.out.println(new Gson().toJson(response));
        if(!"OK".equals(response.status())||!"explore".equals(response.intent()))System.exit(1);
    }
}
