package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonObject;

public record ToolResult(Status status, JsonObject data, String message, boolean truncated, int originalCharacters) {
    public enum Status { SUCCESS, FAILED, REFUSED, CANCELLED }
    public ToolResult { data = data == null ? new JsonObject() : data.deepCopy(); message = message == null ? "" : message; }
    public static ToolResult success(JsonObject data, String message) { return new ToolResult(Status.SUCCESS, data, message, false, 0); }
    public static ToolResult failed(String message) { return new ToolResult(Status.FAILED, new JsonObject(), message, false, 0); }
    public static ToolResult refused(String message) { return new ToolResult(Status.REFUSED, new JsonObject(), message, false, 0); }
    public static ToolResult cancelled() { return new ToolResult(Status.CANCELLED, new JsonObject(), "Operation cancelled", false, 0); }
    public JsonObject toJson() {
        JsonObject result = new JsonObject(); result.addProperty("status", status.name().toLowerCase());
        result.addProperty("message", message); result.add("data", data.deepCopy());
        if (truncated) { result.addProperty("truncated", true); result.addProperty("original_characters", originalCharacters); }
        return result;
    }
}
