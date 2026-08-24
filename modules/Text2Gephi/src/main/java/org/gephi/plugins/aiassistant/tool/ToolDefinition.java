package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonObject;
import java.util.Objects;

public record ToolDefinition(String name, String title, String description, JsonObject inputSchema,
                             ToolRisk risk, String category, boolean cancellable, int maxResultCharacters) {
    public ToolDefinition {
        if (name == null || !name.matches("[a-z][a-z0-9_]{1,63}")) throw new IllegalArgumentException("Invalid tool name: " + name);
        Objects.requireNonNull(title); Objects.requireNonNull(description); Objects.requireNonNull(inputSchema);
        Objects.requireNonNull(risk); Objects.requireNonNull(category);
        inputSchema = inputSchema.deepCopy();
        if (maxResultCharacters < 256) throw new IllegalArgumentException("maxResultCharacters must be at least 256");
    }
}
