package org.gephi.plugins.aiassistant.provider.compatible;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.gephi.plugins.aiassistant.provider.HttpProviderSupport;
import org.gephi.plugins.aiassistant.provider.ModelProvider;
import org.gephi.plugins.aiassistant.provider.ProviderCapabilities;
import org.gephi.plugins.aiassistant.provider.ProviderConfiguration;
import org.gephi.plugins.aiassistant.provider.ProviderException;
import org.gephi.plugins.aiassistant.provider.ProviderJson;
import org.gephi.plugins.aiassistant.provider.ProviderRequest;
import org.gephi.plugins.aiassistant.provider.ProviderResponse;
import org.gephi.plugins.aiassistant.provider.ProviderStreamListener;
import org.gephi.plugins.aiassistant.provider.ToolCall;

public final class OpenAICompatibleProvider implements ModelProvider {
    private final HttpProviderSupport http;
    public OpenAICompatibleProvider(ProviderConfiguration configuration) { this.http = new HttpProviderSupport(configuration); }
    @Override public String id() { return "openai-compatible"; }
    @Override public ProviderCapabilities capabilities() { return ProviderCapabilities.standard(32_000); }
    public JsonObject mapRequest(ProviderRequest request) {
        JsonObject body = new JsonObject(); body.addProperty("model", request.model()); body.addProperty("stream", true); body.addProperty("max_tokens", request.maxOutputTokens());
        JsonArray messages = new JsonArray(); for (ChatMessage m : request.messages()) { JsonObject message = new JsonObject(); message.addProperty("role", m.role().name().toLowerCase());
            if (m.role() == ChatMessage.Role.TOOL) { message.addProperty("tool_call_id", m.toolCallId()); message.addProperty("content", m.content()); }
            else { message.addProperty("content", m.content()); if (!m.toolCalls().isEmpty()) { JsonArray calls = new JsonArray(); for (ToolCall call : m.toolCalls()) { JsonObject c = new JsonObject(); c.addProperty("id", call.id()); c.addProperty("type", "function"); JsonObject f = new JsonObject(); f.addProperty("name", call.name()); f.addProperty("arguments", call.arguments().toString()); c.add("function", f); calls.add(c); } message.add("tool_calls", calls); } }
            messages.add(message); }
        body.add("messages", messages);if(!request.tools().isEmpty()){body.add("tools", ProviderJson.chatTools(request.tools()));body.addProperty("tool_choice", "auto");}return body;
    }
    @Override public ProviderResponse complete(ProviderRequest request, CancellationToken cancellation, ProviderStreamListener listener) {
        StringBuilder text = new StringBuilder(); Map<Integer, CallBuilder> calls = new LinkedHashMap<>(); String[] requestId = {null};
        try { http.stream("chat/completions", mapRequest(request), Map.of(), cancellation, (event, data) -> {
            if (data.has("id")) requestId[0] = data.get("id").getAsString(); if (!data.has("choices") || data.getAsJsonArray("choices").isEmpty()) return;
            JsonObject delta = data.getAsJsonArray("choices").get(0).getAsJsonObject().getAsJsonObject("delta"); if (delta == null) return;
            if (delta.has("content") && !delta.get("content").isJsonNull()) { String d = delta.get("content").getAsString(); text.append(d); listener.onTextDelta(d); }
            if (delta.has("tool_calls")) for (JsonElement element : delta.getAsJsonArray("tool_calls")) { JsonObject tc = element.getAsJsonObject(); int index = tc.get("index").getAsInt(); CallBuilder b = calls.computeIfAbsent(index, k -> new CallBuilder()); if (tc.has("id")) b.id = tc.get("id").getAsString(); if (tc.has("function")) { JsonObject f = tc.getAsJsonObject("function"); if (f.has("name")) b.name = f.get("name").getAsString(); if (f.has("arguments")) b.args.append(f.get("arguments").getAsString()); } }
        }); } catch (ProviderException e) { if (e.statusCode() == 400 && e.getMessage().toLowerCase().matches(".*(tool|function).*")) throw new ProviderException(ProviderException.Kind.INCOMPATIBLE_MODEL, "This endpoint or model does not support tool calling: " + e.getMessage(), e); throw e; }
        List<ToolCall> result = new ArrayList<>(); for (Map.Entry<Integer, CallBuilder> e : calls.entrySet()) { CallBuilder b = e.getValue(); result.add(new ToolCall(b.id == null ? "call_" + e.getKey() : b.id, b.name, ProviderJson.parseArguments(b.args.toString()))); }
        return new ProviderResponse(text.toString(), result, requestId[0]);
    }
    private static final class CallBuilder { String id; String name; StringBuilder args = new StringBuilder(); }
}
