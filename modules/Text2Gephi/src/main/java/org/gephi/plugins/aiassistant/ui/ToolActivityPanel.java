package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.DefaultListModel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import org.gephi.plugins.aiassistant.agent.AgentEvent;

public final class ToolActivityPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final DefaultListModel<String> model = new DefaultListModel<>();
    private final Map<String, Instant> starts = new LinkedHashMap<>();

    public ToolActivityPanel() {
        super(new BorderLayout());
        add(new JScrollPane(new JList<>(model)), BorderLayout.CENTER);
        setBorder(javax.swing.BorderFactory.createTitledBorder(I18n.t("activity.title")));
    }

    public void clear() {
        model.clear();
        starts.clear();
    }

    public void event(AgentEvent event) {
        if (event.toolName() == null) return;
        if (event.type() == AgentEvent.Type.TOOL_STARTED) starts.put(event.toolName(), event.at());
        long duration = starts.containsKey(event.toolName()) ? Duration.between(starts.get(event.toolName()), event.at()).toMillis() : 0;
        String state = switch (event.type()) {
            case TOOL_STARTED -> I18n.t("activity.running");
            case TOOL_SUCCEEDED -> I18n.t("activity.success");
            case TOOL_FAILED -> I18n.t("activity.failed");
            case TOOL_REFUSED -> I18n.t("activity.refused");
            case TOOL_CANCELLED -> I18n.t("activity.cancelled");
            default -> null;
        };
        if (state == null) return;
        String detail = "";
        if (event.details().has("arguments")) detail = " · " + shorten(event.details().get("arguments").toString(), 180);
        if (event.type() != AgentEvent.Type.TOOL_STARTED && event.message() != null && !event.message().isBlank()) {
            detail += " · " + shorten(event.message(), 180);
        }
        model.addElement(event.toolName() + " — " + state + (duration > 0 ? " (" + duration + " ms)" : "") + detail);
    }

    private static String shorten(String value, int maximum) {
        String oneLine = value.replaceAll("\\s+", " ").strip();
        return oneLine.length() <= maximum ? oneLine : oneLine.substring(0, maximum - 1) + "…";
    }
}
