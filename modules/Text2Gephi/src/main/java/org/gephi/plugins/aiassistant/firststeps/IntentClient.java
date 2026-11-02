package org.gephi.plugins.aiassistant.firststeps;

import com.google.gson.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.gephi.firststeps.*;

public final class IntentClient {
    /** Public operator endpoint only; never an application credential. No call on startup. */
    public static final String DEFAULT_ENDPOINT="https://nocodefunctions.com/v1/intent";
    public static URI endpoint(String url){
        if(url==null||url.isBlank())throw new IllegalArgumentException("SERVICE_NOT_CONFIGURED");
        URI u=URI.create(url);boolean local=Set.of("localhost","127.0.0.1","::1","[::1]").contains(u.getHost());
        if(u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||!("https".equals(u.getScheme())||local&&"http".equals(u.getScheme())))throw new IllegalArgumentException("HTTPS_REQUIRED");
        if(!"/v1/intent".equals(u.getPath()))throw new IllegalArgumentException("INTENT_PATH_REQUIRED");return u;
    }
    public static IntentProtocol.Response resolve(String url,Workflow workflow,String step,String locale,String text)throws Exception{
        String error=TextLimits.error(text);if(error!=null)throw new IllegalArgumentException(error);
        IntentProtocol.Request r=new IntentProtocol.Request(UUID.randomUUID().toString(),workflow.version(),step,locale,text,new JsonObject());
        HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).followRedirects(HttpClient.Redirect.NEVER).build();
        HttpRequest request=HttpRequest.newBuilder(endpoint(url)).timeout(Duration.ofSeconds(12)).header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(new Gson().toJson(r))).build();
        HttpResponse<byte[]> response=BoundedHttp.send(client,request,4096,Duration.ofSeconds(12));
        {
            IntentProtocol.Response result=new Gson().fromJson(IntentProtocol.strictJson(response.body(),4096),IntentProtocol.Response.class);
            // Proxy admission precedes reading the body, so it cannot echo a request ID.
            // Accept only this bounded non-action outcome; decisions still require an exact ID.
            if(response.statusCode()==429&&"RATE_LIMITED".equals(result.status())&&"".equals(result.requestId()))
                return new IntentProtocol.Response(r.requestId(),"RATE_LIMITED",null,0,null);
            if(!r.requestId().equals(result.requestId())||result.status()==null)throw new IllegalStateException("UNAVAILABLE");
            if(result.status().equals("OK") && (!workflow.intents(step).contains(result.intent())||!Double.isFinite(result.confidence())||result.confidence()<.8||result.confidence()>1))throw new IllegalStateException("INVALID_INTENT");
            return result;
        }
    }
}
