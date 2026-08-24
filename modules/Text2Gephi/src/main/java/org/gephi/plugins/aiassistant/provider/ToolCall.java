package org.gephi.plugins.aiassistant.provider;

import com.google.gson.JsonObject;
import java.util.Objects;

public record ToolCall(String id, String name, JsonObject arguments) {
    public ToolCall { Objects.requireNonNull(id); Objects.requireNonNull(name); arguments = arguments == null ? new JsonObject() : arguments.deepCopy(); }
}
