package org.gephi.plugins.aiassistant.provider;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;

public final class ProviderJson {
    private ProviderJson() { }
    public static JsonArray openAiTools(List<ToolDefinition> definitions) {
        JsonArray tools = new JsonArray(); for (ToolDefinition d : definitions) { JsonObject t = new JsonObject(); t.addProperty("type", "function"); t.addProperty("name", d.name()); t.addProperty("description", d.description()); t.add("parameters", d.inputSchema().deepCopy()); /* Gephi tools intentionally have optional arguments. OpenAI strict schemas require every property to be required, so strict mode would reject valid definitions such as list_columns.target. Local validation remains authoritative before execution. */ t.addProperty("strict", false); tools.add(t); } return tools;
    }
    public static JsonArray chatTools(List<ToolDefinition> definitions) {
        JsonArray tools = new JsonArray(); for (ToolDefinition d : definitions) { JsonObject t = new JsonObject(); t.addProperty("type", "function"); JsonObject f = new JsonObject(); f.addProperty("name", d.name()); f.addProperty("description", d.description()); f.add("parameters", d.inputSchema().deepCopy()); t.add("function", f); tools.add(t); } return tools;
    }
    public static JsonArray anthropicTools(List<ToolDefinition> definitions) {
        JsonArray tools = new JsonArray(); for (ToolDefinition d : definitions) { JsonObject t = new JsonObject(); t.addProperty("name", d.name()); t.addProperty("description", d.description()); t.add("input_schema", d.inputSchema().deepCopy()); tools.add(t); } return tools;
    }
    public static JsonObject parseArguments(String json) {
        if (json == null || json.isBlank()) return new JsonObject();
        try { return JsonParser.parseString(json).getAsJsonObject(); } catch (RuntimeException e) { throw new ProviderException(ProviderException.Kind.INVALID_RESPONSE, "Provider emitted invalid tool arguments", e); }
    }
    public static String string(JsonObject o, String name) { return o.has(name) && !o.get(name).isJsonNull() ? o.get(name).getAsString() : ""; }
}
