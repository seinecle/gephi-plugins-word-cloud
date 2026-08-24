package org.gephi.plugins.aiassistant.tool;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.gephi.plugins.aiassistant.safety.OutputLimiter;

public final class ToolRegistry {
    private final Map<String, GephiTool> tools = new LinkedHashMap<>();
    private final OutputLimiter outputLimiter;
    public ToolRegistry(OutputLimiter limiter) { this.outputLimiter = Objects.requireNonNull(limiter); }
    public synchronized void register(GephiTool tool) {
        String name = tool.definition().name(); if (tools.putIfAbsent(name, tool) != null) throw new IllegalArgumentException("Duplicate tool name: " + name);
    }
    public synchronized Collection<GephiTool> all() { return List.copyOf(tools.values()); }
    public synchronized List<ToolDefinition> availableDefinitions() { return tools.values().stream().filter(GephiTool::isAvailable).map(GephiTool::definition).toList(); }
    public ToolResult execute(String name, JsonObject arguments, ToolContext context) {
        GephiTool tool; synchronized (this) { tool = tools.get(name); }
        if (tool == null || !tool.isAvailable()) return ToolResult.failed("Unknown or unavailable tool: " + name);
        List<String> errors = ToolArguments.validate(tool.definition().inputSchema(), arguments);
        if (!errors.isEmpty()) return ToolResult.failed("Invalid arguments: " + String.join("; ", errors));
        context.cancellation().throwIfCancelled();
        try { return outputLimiter.limit(tool.execute(arguments, context), tool.definition().maxResultCharacters()); }
        catch (org.gephi.plugins.aiassistant.provider.ProviderException e) { if (e.kind() == org.gephi.plugins.aiassistant.provider.ProviderException.Kind.CANCELLED) return ToolResult.cancelled(); throw e; }
        catch (Exception e) { return ToolResult.failed(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()); }
    }
    public synchronized GephiTool find(String name) { return tools.get(name); }
    public synchronized List<String> names() { return new ArrayList<>(tools.keySet()); }
}
