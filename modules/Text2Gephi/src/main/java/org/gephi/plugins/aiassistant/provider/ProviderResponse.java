package org.gephi.plugins.aiassistant.provider;

import java.util.List;

public record ProviderResponse(String text, List<ToolCall> toolCalls, String requestId, ProviderUsage usage) {
    public ProviderResponse { text = text == null ? "" : text; toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls); usage = usage == null ? ProviderUsage.EMPTY : usage; }
    public ProviderResponse(String text, List<ToolCall> toolCalls, String requestId) { this(text, toolCalls, requestId, ProviderUsage.EMPTY); }
}
