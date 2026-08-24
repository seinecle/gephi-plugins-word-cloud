package org.gephi.plugins.aiassistant.provider;

import java.util.List;

public record ChatMessage(Role role, String content, String toolCallId, List<ToolCall> toolCalls) {
    public enum Role { SYSTEM, USER, ASSISTANT, TOOL }
    public ChatMessage { content = content == null ? "" : content; toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls); }
    public static ChatMessage system(String text) { return new ChatMessage(Role.SYSTEM, text, null, List.of()); }
    public static ChatMessage user(String text) { return new ChatMessage(Role.USER, text, null, List.of()); }
    public static ChatMessage assistant(String text, List<ToolCall> calls) { return new ChatMessage(Role.ASSISTANT, text, null, calls); }
    public static ChatMessage tool(String callId, String result) { return new ChatMessage(Role.TOOL, result, callId, List.of()); }
}
