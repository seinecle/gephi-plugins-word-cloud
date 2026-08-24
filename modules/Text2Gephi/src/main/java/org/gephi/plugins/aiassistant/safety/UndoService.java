package org.gephi.plugins.aiassistant.safety;

import org.gephi.plugins.aiassistant.tool.ToolResult;

public interface UndoService {
    record Snapshot(boolean created, String message) { }
    Snapshot snapshot(String action);
    ToolResult restore();
    boolean available();
}
