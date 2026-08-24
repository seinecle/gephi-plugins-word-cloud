package org.gephi.plugins.aiassistant.tool;

import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.plugins.aiassistant.safety.ConfirmationService;
import org.gephi.plugins.aiassistant.safety.UndoService;

public record ToolContext(CancellationToken cancellation, ConfirmationService confirmations, UndoService undo, boolean external) { }
