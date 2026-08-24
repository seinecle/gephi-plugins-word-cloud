package org.gephi.plugins.aiassistant.safety;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.gephi.plugins.aiassistant.tool.ToolResult;

public final class OutputLimiter {
    private final int globalMaximum;
    public OutputLimiter(int globalMaximum) { if (globalMaximum < 256) throw new IllegalArgumentException(); this.globalMaximum = globalMaximum; }
    public ToolResult limit(ToolResult result, int toolMaximum) {
        int maximum = Math.min(globalMaximum, toolMaximum); String json = result.data().toString();
        if (json.length() <= maximum) return result;
        JsonObject summary = new JsonObject(); summary.addProperty("summary", "Result omitted because it exceeded the configured local disclosure limit");
        summary.addProperty("original_characters", json.length()); summary.addProperty("truncated", true);
        return new ToolResult(result.status(), summary, result.message(), true, json.length());
    }
    public String limitText(String text) {
        if (text.length() <= globalMaximum) return text;
        JsonObject o = new JsonObject(); o.addProperty("summary", text.substring(0, Math.max(0, globalMaximum - 160))); o.addProperty("truncated", true); o.addProperty("original_characters", text.length()); return o.toString();
    }
}
