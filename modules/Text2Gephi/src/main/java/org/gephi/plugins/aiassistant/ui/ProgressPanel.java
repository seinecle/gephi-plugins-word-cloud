package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.Timer;

/** Compact, non-blocking feedback for the active agent request. */
public final class ProgressPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JLabel status = new JLabel();
    private final JLabel elapsed = new JLabel();
    private final JProgressBar progress = new JProgressBar();
    private final Timer timer = new Timer(1_000, event -> refreshElapsed());
    private long startedNanos;

    public ProgressPanel() {
        super(new BorderLayout(8, 0));
        setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(110, 14));
        progress.getAccessibleContext().setAccessibleName(I18n.t("progress.accessible"));
        add(status, BorderLayout.WEST);
        add(progress, BorderLayout.CENTER);
        add(elapsed, BorderLayout.EAST);
        setVisible(false);
    }

    public void start() {
        startedNanos = System.nanoTime();
        status.setText(I18n.t("progress.thinking"));
        elapsed.setText(I18n.t("progress.elapsed", 0));
        progress.setIndeterminate(true);
        setVisible(true);
        timer.restart();
    }

    public void thinking() { setStatus(I18n.t("progress.thinking")); }
    public void runningTool(String toolName) { setStatus(I18n.t("progress.tool", toolName == null ? "" : toolName)); }
    public void verifying() { setStatus(I18n.t("progress.verifying")); }
    public void writing() { setStatus(I18n.t("progress.writing")); }

    public void stop() {
        timer.stop();
        progress.setIndeterminate(false);
        setVisible(false);
    }

    private void setStatus(String value) {
        if (isVisible()) status.setText(value);
    }

    private void refreshElapsed() {
        long seconds = Math.max(0, (System.nanoTime() - startedNanos) / 1_000_000_000L);
        elapsed.setText(I18n.t("progress.elapsed", seconds));
    }

    boolean isRunning() { return timer.isRunning(); }
    String statusText() { return status.getText(); }
}
