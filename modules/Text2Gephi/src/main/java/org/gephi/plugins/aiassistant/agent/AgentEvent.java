package org.gephi.plugins.aiassistant.agent;

import com.google.gson.JsonObject;
import java.time.Instant;

public record AgentEvent(Type type, Instant at, String message, String toolName, JsonObject details) {
    public enum Type { STARTED, TEXT_DELTA, TOOL_STARTED, TOOL_SUCCEEDED, TOOL_FAILED, TOOL_REFUSED, TOOL_CANCELLED, METRICS, COMPLETED, ERROR, CANCELLED }
    public AgentEvent { at = at == null ? Instant.now() : at; details = details == null ? new JsonObject() : details.deepCopy(); }
    public static AgentEvent of(Type type, String message) { return new AgentEvent(type, Instant.now(), message, null, new JsonObject()); }
}
