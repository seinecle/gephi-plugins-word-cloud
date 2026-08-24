package org.gephi.plugins.aiassistant.safety;

import com.google.gson.JsonObject;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;

public interface ConfirmationService {
    record Request(String callId, ToolDefinition tool, JsonObject arguments, String target, boolean reversible) { }
    CompletableFuture<Boolean> confirm(Request request, Duration timeout);
    static ConfirmationService denyExternal() { return (request, timeout) -> CompletableFuture.completedFuture(false); }
    static ConfirmationService allowAllForTests() { return (request, timeout) -> CompletableFuture.completedFuture(true); }
}
