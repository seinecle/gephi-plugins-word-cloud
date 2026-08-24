package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

public final class JsonSchemas {
    private JsonSchemas() { }
    public static JsonObject object() { JsonObject s = new JsonObject(); s.addProperty("type", "object"); s.add("properties", new JsonObject()); s.addProperty("additionalProperties", false); return s; }
    public static JsonObject string(String description) { JsonObject s = typed("string", description); return s; }
    public static JsonObject number(String description) { return typed("number", description); }
    public static JsonObject integer(String description) { return typed("integer", description); }
    public static JsonObject bool(String description) { return typed("boolean", description); }
    public static JsonObject array(JsonObject items, String description) { JsonObject s = typed("array", description); s.add("items", items); return s; }
    public static JsonObject enumString(String description, String... values) { JsonObject s = string(description); JsonArray a = new JsonArray(); for (String v : values) a.add(v); s.add("enum", a); return s; }
    public static JsonObject property(JsonObject schema, String name, JsonObject property, boolean required) {
        schema.getAsJsonObject("properties").add(name, property);
        if (required) { JsonArray a = schema.has("required") ? schema.getAsJsonArray("required") : new JsonArray(); a.add(name); schema.add("required", a); }
        return schema;
    }
    private static JsonObject typed(String type, String description) { JsonObject s = new JsonObject(); s.addProperty("type", type); s.addProperty("description", description); return s; }
}
