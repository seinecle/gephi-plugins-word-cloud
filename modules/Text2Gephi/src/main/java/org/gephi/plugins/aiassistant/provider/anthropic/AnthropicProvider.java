package org.gephi.plugins.aiassistant.provider.anthropic;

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
import org.gephi.plugins.aiassistant.provider.ProviderJson;
import org.gephi.plugins.aiassistant.provider.ProviderRequest;
import org.gephi.plugins.aiassistant.provider.ProviderResponse;
import org.gephi.plugins.aiassistant.provider.ProviderStreamListener;
import org.gephi.plugins.aiassistant.provider.ToolCall;

public final class AnthropicProvider implements ModelProvider {
    private final ProviderConfiguration configuration; private final HttpProviderSupport http;
    public AnthropicProvider(ProviderConfiguration configuration) { this.configuration = configuration; this.http = new HttpProviderSupport(configuration); }
    @Override public String id() { return "anthropic"; }
    @Override public ProviderCapabilities capabilities() { return ProviderCapabilities.standard(200_000); }
    public JsonObject mapRequest(ProviderRequest request) {
        JsonObject body = new JsonObject(); body.addProperty("model", request.model()); body.addProperty("stream", true); body.addProperty("max_tokens", request.maxOutputTokens());
        StringBuilder system = new StringBuilder(); JsonArray messages = new JsonArray();
        for (ChatMessage m : request.messages()) {
            if (m.role() == ChatMessage.Role.SYSTEM) { if (!system.isEmpty()) system.append("\n\n"); system.append(m.content()); continue; }
            JsonObject message = new JsonObject(); message.addProperty("role", m.role() == ChatMessage.Role.ASSISTANT ? "assistant" : "user"); JsonArray content = new JsonArray();
            if (!m.content().isBlank()) { JsonObject text = new JsonObject(); text.addProperty("type", "text"); text.addProperty("text", m.content()); content.add(text); }
            if (m.role() == ChatMessage.Role.ASSISTANT) for (ToolCall call : m.toolCalls()) { JsonObject use = new JsonObject(); use.addProperty("type", "tool_use"); use.addProperty("id", call.id()); use.addProperty("name", call.name()); use.add("input", call.arguments().deepCopy()); content.add(use); }
            if (m.role() == ChatMessage.Role.TOOL) { JsonObject result = new JsonObject(); result.addProperty("type", "tool_result"); result.addProperty("tool_use_id", m.toolCallId()); result.addProperty("content", m.content()); content.add(result); }
            message.add("content", content); messages.add(message);
        }
        body.addProperty("system", system.toString()); body.add("messages", messages);if(!request.tools().isEmpty())body.add("tools", ProviderJson.anthropicTools(request.tools())); return body;
    }
    @Override public ProviderResponse complete(ProviderRequest request, CancellationToken cancellation, ProviderStreamListener listener) {
        StringBuilder text = new StringBuilder(); Map<Integer, CallBuilder> calls = new LinkedHashMap<>(); String[] requestId = {null};
        char[] apiKey = configuration.apiKey(); Map<String,String> headers = new LinkedHashMap<>();
        try { if (apiKey.length > 0) headers.put("x-api-key", new String(apiKey)); } finally { java.util.Arrays.fill(apiKey, '\0'); }
        headers.put("anthropic-version", "2023-06-01");
        http.stream("messages", mapRequest(request), headers, cancellation, (event, data) -> {
            String type = ProviderJson.string(data, "type");
            if (type.equals("message_start") && data.has("message")) requestId[0] = ProviderJson.string(data.getAsJsonObject("message"), "id");
            else if (type.equals("content_block_start")) { int index = data.get("index").getAsInt(); JsonObject block = data.getAsJsonObject("content_block"); if ("tool_use".equals(ProviderJson.string(block, "type"))) { CallBuilder b = new CallBuilder(); b.id = ProviderJson.string(block, "id"); b.name = ProviderJson.string(block, "name"); if (block.has("input") && block.get("input").isJsonObject() && block.getAsJsonObject("input").size() > 0) b.args.append(block.get("input").toString()); calls.put(index, b); } }
            else if (type.equals("content_block_delta")) { int index = data.get("index").getAsInt(); JsonObject delta = data.getAsJsonObject("delta"); String deltaType = ProviderJson.string(delta, "type"); if (deltaType.equals("text_delta")) { String d = ProviderJson.string(delta, "text"); text.append(d); listener.onTextDelta(d); } else if (deltaType.equals("input_json_delta")) calls.computeIfAbsent(index, k -> new CallBuilder()).args.append(ProviderJson.string(delta, "partial_json")); }
        });
        List<ToolCall> result = new ArrayList<>(); for (CallBuilder b : calls.values()) result.add(new ToolCall(b.id, b.name, ProviderJson.parseArguments(b.args.toString())));
        return new ProviderResponse(text.toString(), result, requestId[0]);
    }
    private static final class CallBuilder { String id; String name; StringBuilder args = new StringBuilder(); }
}
