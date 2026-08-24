package org.gephi.plugins.aiassistant.mcp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;

public final class McpToolAdapter {
    public JsonObject toMcp(ToolDefinition d){JsonObject o=new JsonObject();o.addProperty("name",d.name());o.addProperty("title",d.title());o.addProperty("description",d.description());o.add("inputSchema",d.inputSchema().deepCopy());JsonObject annotations=new JsonObject();annotations.addProperty("readOnlyHint",d.risk()==org.gephi.plugins.aiassistant.tool.ToolRisk.READ_ONLY);annotations.addProperty("destructiveHint",d.risk()==org.gephi.plugins.aiassistant.tool.ToolRisk.DESTRUCTIVE||d.risk()==org.gephi.plugins.aiassistant.tool.ToolRisk.PROJECT_REPLACEMENT);annotations.addProperty("idempotentHint",d.risk()==org.gephi.plugins.aiassistant.tool.ToolRisk.READ_ONLY);o.add("annotations",annotations);return o;}
}
