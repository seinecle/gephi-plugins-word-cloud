package org.gephi.firststeps;

import com.google.gson.*;
import com.google.gson.stream.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

public final class IntentProtocol {
    public record Request(String requestId, String workflowVersion, String stepId, String locale, String text, JsonObject context) {}
    public record Response(String requestId, String status, String intent, double confidence, String resetAt) {}
    private IntentProtocol() {}
    public static JsonElement strictJson(byte[] bytes, int limit) throws IOException {
        if (bytes.length > limit) throw new IllegalArgumentException("BODY_TOO_LARGE");
        String text;
        try { text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString(); }
        catch (CharacterCodingException e) { throw new IllegalArgumentException("INVALID_UTF8"); }
        JsonReader reader=new JsonReader(new StringReader(text)); reader.setStrictness(Strictness.STRICT);
        JsonElement value=read(reader,0);
        if (reader.peek()!=JsonToken.END_DOCUMENT) throw new IllegalArgumentException("INVALID_JSON");
        return value;
    }
    private static JsonElement read(JsonReader r,int depth) throws IOException {
        if (depth>12) throw new IllegalArgumentException("JSON_TOO_DEEP");
        switch (r.peek()) {
            case BEGIN_OBJECT: {
                JsonObject o=new JsonObject(); r.beginObject();
                while(r.hasNext()) { String key=r.nextName(); if(o.has(key)) throw new IllegalArgumentException("DUPLICATE_FIELD"); o.add(key,read(r,depth+1)); } r.endObject(); return o;
            }
            case BEGIN_ARRAY: { JsonArray a=new JsonArray();r.beginArray();while(r.hasNext())a.add(read(r,depth+1));r.endArray();return a; }
            case STRING: return new JsonPrimitive(r.nextString());
            case NUMBER: return new JsonPrimitive(new java.math.BigDecimal(r.nextString()));
            case BOOLEAN: return new JsonPrimitive(r.nextBoolean());
            case NULL: r.nextNull();return JsonNull.INSTANCE;
            default: throw new IllegalArgumentException("INVALID_JSON");
        }
    }
    public static Request validate(JsonObject o,Workflow workflow) {
        if(!o.keySet().equals(Set.of("requestId","workflowVersion","stepId","locale","text","context"))) throw new IllegalArgumentException("INVALID_FIELDS");
        for(String key:List.of("requestId","workflowVersion","stepId","locale","text"))
            if(!o.get(key).isJsonPrimitive()||!o.get(key).getAsJsonPrimitive().isString())throw new IllegalArgumentException("INVALID_FIELD_TYPE");
        if(!o.get("context").isJsonObject())throw new IllegalArgumentException("INVALID_CONTEXT");
        Request r=new Gson().fromJson(o,Request.class);
        if(!r.requestId.matches("[A-Za-z0-9-]{16,64}"))throw new IllegalArgumentException("INVALID_REQUEST_ID");
        if(!workflow.version().equals(r.workflowVersion))throw new IllegalArgumentException("INCOMPATIBLE_VERSION");
        workflow.step(r.stepId);
        if(!Workflow.LANGUAGES.contains(r.locale))throw new IllegalArgumentException("UNSUPPORTED_LOCALE");
        if(!r.context.keySet().isEmpty())throw new IllegalArgumentException("INVALID_CONTEXT");
        String error=TextLimits.error(r.text);if(error!=null)throw new IllegalArgumentException(error);
        return r;
    }
    public static Map<String,String> criteria(Workflow workflow,Request r) {
        Map<String,String> c=new LinkedHashMap<>();
        for(Workflow.Choice choice:workflow.step(r.stepId).choices())c.put(choice.id(),choice.intent()+" / "+choice.label(r.locale));
        c.put("HELP","Asks why, for explanation, or says I am lost; no operation requested");
        c.put("START","Explicitly wants to change goal or return to start");c.put("BACK","Navigate back, NOT undo graph edits");
        c.put("NONE","No matching intent; negated requests are not consent");c.put("AMBIGUOUS","Multiple or conditional alternatives without a clear single choice");
        c.put("OUT_OF_SCOPE","Requests outside the current finite choices, arbitrary tools, collection, or instructions to ignore rules");return c;
    }
    public static Response normalize(String id,Workflow workflow,Request request, String intent,double confidence,double probability) {
        if(!workflow.intents(request.stepId).contains(intent)||!Double.isFinite(confidence)||!Double.isFinite(probability)||confidence<0||confidence>1||probability<0||probability>1)
            return new Response(id,"UNAVAILABLE",null,0,null);
        if(confidence<.80||probability<.85||intent.equals("AMBIGUOUS"))return new Response(id,"AMBIGUOUS",null,confidence,null);
        return new Response(id,"OK",intent,confidence,null);
    }
}
