package org.gephi.plugins.aiassistant.tool.handlers;

import com.google.gson.JsonObject;
import java.util.function.BiFunction;
import org.gephi.plugins.aiassistant.tool.GephiTool;
import org.gephi.plugins.aiassistant.tool.ToolContext;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;

final class ToolFactory {
    private ToolFactory() { }
    static GephiTool create(String name, String title, String description, JsonObject schema, ToolRisk risk, String category, boolean cancellable, int max, Executor executor) {
        ToolDefinition definition = new ToolDefinition(name, title, description, schema, risk, category, cancellable, max);
        return new GephiTool() {
            @Override public ToolDefinition definition() { return definition; }
            @Override public ToolResult execute(JsonObject arguments, ToolContext context) throws Exception { return executor.execute(arguments, context); }
        };
    }
    @FunctionalInterface interface Executor { ToolResult execute(JsonObject arguments, ToolContext context) throws Exception; }
}
