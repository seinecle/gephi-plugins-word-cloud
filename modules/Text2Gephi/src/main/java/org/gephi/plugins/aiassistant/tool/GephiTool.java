package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonObject;

public interface GephiTool {
    ToolDefinition definition();
    ToolResult execute(JsonObject arguments, ToolContext context) throws Exception;
    default boolean isAvailable() { return true; }
    default void cancel() { }
}
