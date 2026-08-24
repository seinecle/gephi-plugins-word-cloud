package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ToolArguments {
    private ToolArguments() { }
    public static List<String> validate(JsonObject schema, JsonObject value) {
        List<String> errors = new ArrayList<>(); validateAt(schema, value, "$", errors); return List.copyOf(errors);
    }
    private static void validateAt(JsonObject schema, JsonElement value, String path, List<String> errors) {
        String type = schema.has("type") ? schema.get("type").getAsString() : null;
        if (type != null && !matches(type, value)) { errors.add(path + " must be " + type); return; }
        if (schema.has("enum") && value.isJsonPrimitive()) {
            boolean found = false; for (JsonElement e : schema.getAsJsonArray("enum")) if (e.equals(value)) found = true;
            if (!found) errors.add(path + " is not an allowed value");
        }
        if (value.isJsonObject()) {
            JsonObject object = value.getAsJsonObject(); JsonObject properties = schema.has("properties") ? schema.getAsJsonObject("properties") : new JsonObject();
            if (schema.has("required")) for (JsonElement required : schema.getAsJsonArray("required")) if (!object.has(required.getAsString())) errors.add(path + "." + required.getAsString() + " is required");
            if (schema.has("additionalProperties") && !schema.get("additionalProperties").getAsBoolean()) {
                Set<String> allowed = new HashSet<>(); properties.keySet().forEach(allowed::add);
                for (String key : object.keySet()) if (!allowed.contains(key)) errors.add(path + "." + key + " is not allowed");
            }
            for (String key : object.keySet()) if (properties.has(key)) validateAt(properties.getAsJsonObject(key), object.get(key), path + "." + key, errors);
        } else if (value.isJsonArray() && schema.has("items")) {
            JsonArray array = value.getAsJsonArray(); for (int i = 0; i < array.size(); i++) validateAt(schema.getAsJsonObject("items"), array.get(i), path + "[" + i + "]", errors);
        }
    }
    private static boolean matches(String type, JsonElement value) {
        if (value == null || value.isJsonNull()) return false;
        return switch (type) {
            case "object" -> value.isJsonObject(); case "array" -> value.isJsonArray();
            case "string" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isString();
            case "boolean" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isBoolean();
            case "number" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber();
            case "integer" -> value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber() && Math.rint(value.getAsDouble()) == value.getAsDouble();
            default -> true;
        };
    }
}
