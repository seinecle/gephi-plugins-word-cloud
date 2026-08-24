package org.gephi.plugins.aiassistant.provider;

import java.util.List;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;

public record ProviderRequest(String model, List<ChatMessage> messages, List<ToolDefinition> tools, int maxOutputTokens,
        String previousResponseId, String promptCacheKey, String textVerbosity, ReasoningEffort reasoningEffort) {
    public ProviderRequest { messages = List.copyOf(messages); tools = List.copyOf(tools); }
    public ProviderRequest(String model, List<ChatMessage> messages, List<ToolDefinition> tools, int maxOutputTokens) {
        this(model, messages, tools, maxOutputTokens, null, null, null, ReasoningEffort.AUTO);
    }
}
