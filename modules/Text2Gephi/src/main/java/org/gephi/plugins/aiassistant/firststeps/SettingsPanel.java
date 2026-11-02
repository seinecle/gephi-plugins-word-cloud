package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

/** User settings first; connection details and attribution are optional disclosures. */
final class SettingsPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final FirstStepsStyle style = new FirstStepsStyle();
    private final JPanel content = new Body();
    private final JCheckBox online = new JCheckBox(I18n.text("ui.settings.online"));
    private final JTextField endpoint = new JTextField();
    private final JTextArea error = text("", 13, false, style.accent);
    private final JPanel connection = new JPanel();
    private final JToggleButton advanced = new JToggleButton();
    private final JButton save = new JButton(I18n.text("ui.settings.save"));
    private final JButton cancel = new JButton(I18n.text("ui.settings.cancel"));
    private final String remembered;

    record Result(String serviceUrl, String rememberedUrl) {}

    SettingsPanel(String currentUrl, String rememberedUrl) {
        super(new BorderLayout());
        remembered = !currentUrl.isBlank() ? currentUrl : rememberedUrl.isBlank() ? IntentClient.DEFAULT_ENDPOINT : rememberedUrl;
        setBackground(style.surface);
        setBorder(BorderFactory.createEmptyBorder(20, 20, 16, 20));
        JTextArea title = text(I18n.text("ui.settings"), 22, true, style.ink);
        title.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));
        add(title, BorderLayout.NORTH);
        column(content);
        content.add(text(I18n.text("ui.settings.messages"), 16, true, style.ink));
        gap(content, 10);
        content.add(text(I18n.text("ui.settings.offline"), 14, false, style.ink));
        gap(content, 14);
        online.setSelected(!currentUrl.isBlank());
        online.setFont(style.body);
        online.setForeground(style.ink);
        online.setOpaque(false);
        online.setBorder(BorderFactory.createEmptyBorder());
        online.setAlignmentX(LEFT_ALIGNMENT);
        content.add(online);
        gap(content, 8);
        content.add(text(I18n.text("ui.settings.info"), 13, false, style.muted));
        gap(content, 24);
        content.add(text(I18n.text("ui.settings.language"), 16, true, style.ink));
        gap(content, 8);
        content.add(text(I18n.text("ui.language.native"), 13, false, style.muted));
        gap(content, 22);

        column(connection);
        connection.setBorder(BorderFactory.createEmptyBorder(10, 0, 12, 0));
        JLabel address = new JLabel(I18n.text("ui.settings.address"));
        address.setFont(style.body.deriveFont(13f));address.setForeground(style.ink);
        address.setAlignmentX(LEFT_ALIGNMENT);address.setLabelFor(endpoint);
        connection.add(address);gap(connection, 6);
        endpoint.setText(remembered);
        endpoint.setFont(style.body.deriveFont(13f));endpoint.setForeground(style.ink);
        endpoint.setBackground(style.surface);endpoint.setCaretColor(style.accent);
        endpoint.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(style.line),BorderFactory.createEmptyBorder(8, 8, 8, 8)));
        endpoint.getAccessibleContext().setAccessibleName(I18n.text("ui.settings.address"));
        endpoint.setAlignmentX(LEFT_ALIGNMENT);
        endpoint.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        connection.add(endpoint);gap(connection, 8);
        connection.add(text(I18n.text("ui.settings.address.help"), 12, false, style.muted));
        gap(connection, 10);
        JButton reset = new JButton(I18n.text("ui.settings.reset"));style.button(reset, true);
        reset.setAlignmentX(LEFT_ALIGNMENT);
        reset.addActionListener(e -> endpoint.setText(IntentClient.DEFAULT_ENDPOINT));
        connection.add(reset);gap(connection, 14);
        connection.add(text(I18n.text("ui.settings.sent"), 12, false, style.muted));
        gap(connection, 12);
        connection.add(text(I18n.text("ui.language.italian.help"), 12, false, style.muted));
        disclosure(advanced, "ui.settings.advanced", connection);
        gap(content, 6);

        JPanel about = new JPanel();column(about);
        about.setBorder(BorderFactory.createEmptyBorder(10, 0, 8, 0));
        about.add(text(I18n.text("ui.credits"), 13, false, style.muted));
        gap(about, 10);
        link(about, "ui.settings.original", "https://github.com/MattArtzAnthro/gephi-ai");
        gap(about, 6);
        link(about, "ui.settings.tutorials", "https://seinecle.github.io/gephi-tutorials/");
        disclosure(new JToggleButton(), "ui.about", about);
        gap(content, 12);

        JScrollPane scroll = new JScrollPane(content);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(style.surface);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){content.invalidate();connection.invalidate();about.invalidate();content.revalidate();}
        });
        add(scroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(0, 10));footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));
        error.setVisible(false);footer.add(error, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));actions.setOpaque(false);
        style.button(cancel, false);style.button(save, true);save.setForeground(style.accent);
        actions.add(cancel);actions.add(save);footer.add(actions, BorderLayout.SOUTH);add(footer, BorderLayout.SOUTH);
        online.addActionListener(e -> {endpoint.setEnabled(online.isSelected());reset.setEnabled(online.isSelected());error.setVisible(false);content.revalidate();});
        endpoint.setEnabled(online.isSelected());reset.setEnabled(online.isSelected());
        setPreferredSize(new Dimension(480, 470));
    }

    Result result() {
        String url = endpoint.getText().strip();
        if (online.isSelected()) {
            if (java.net.URI.create(url).getHost() == null) throw new IllegalArgumentException("INVALID_HOST");
            IntentClient.endpoint(url);
        }
        return new Result(online.isSelected() ? url : "", online.isSelected() ? url : remembered);
    }

    void showDialog(Component owner, Consumer<Result> apply) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(owner), I18n.text("ui.settings"), Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setContentPane(this);
        dialog.getRootPane().setDefaultButton(save);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            Result result;
            try {result = result();}
            catch (IllegalArgumentException ex) {
                error.setText(I18n.text("ui.settings.invalid"));error.setVisible(true);
                if(!advanced.isSelected())advanced.doClick();
                revalidate();dialog.validate();endpoint.requestFocusInWindow();
                SwingUtilities.invokeLater(() -> {dialog.validate();endpoint.scrollRectToVisible(new Rectangle(0, 0, endpoint.getWidth(), endpoint.getHeight()));});
                return;
            }
            apply.accept(result);dialog.dispose();
        });
        dialog.pack();
        Rectangle screen = owner.getGraphicsConfiguration() == null ? new Rectangle(0, 0, 1024, 768) : owner.getGraphicsConfiguration().getBounds();
        dialog.setSize(Math.min(dialog.getWidth(), screen.width-60), Math.min(dialog.getHeight(), screen.height-80));
        dialog.setLocationRelativeTo(owner);dialog.setVisible(true);
    }

    private JTextArea text(String value, float size, boolean bold, Color color) {
        JTextArea text = new FirstStepsStyle.WrappingText();
        style.text(text, size, bold, color);text.setText(value);text.setColumns(34);text.setFocusable(false);
        return text;
    }
    private void disclosure(JToggleButton toggle, String key, JPanel detail) {
        String caption = I18n.text(key);
        style.button(toggle, false);toggle.setHorizontalAlignment(SwingConstants.LEFT);
        toggle.setAlignmentX(LEFT_ALIGNMENT);toggle.setText("▸  "+caption);
        toggle.getAccessibleContext().setAccessibleName(caption);
        toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        detail.setVisible(false);
        toggle.addActionListener(e -> {
            detail.setVisible(toggle.isSelected());toggle.setText((toggle.isSelected()?"▾  ":"▸  ")+caption);content.revalidate();
            if(toggle.isSelected())SwingUtilities.invokeLater(() -> detail.scrollRectToVisible(new Rectangle(0,0,detail.getWidth(),Math.min(detail.getHeight(),300))));
        });
        content.add(toggle);content.add(detail);
    }
    private void link(JPanel parent, String key, String url) {
        JButton link = new JButton(I18n.text(key));style.button(link, false);
        link.setForeground(style.accent);link.setHorizontalAlignment(SwingConstants.LEFT);
        link.setAlignmentX(LEFT_ALIGNMENT);link.setToolTipText(url);
        link.addActionListener(e -> {
            try {org.openide.awt.HtmlBrowser.URLDisplayer.getDefault().showURL(java.net.URI.create(url).toURL());}
            catch (Exception ex) {error.setText(I18n.text("ui.resource.open")+" "+url);error.setVisible(true);content.revalidate();}
        });
        parent.add(link);
    }
    private static void column(JPanel panel) {panel.setOpaque(false);panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));panel.setAlignmentX(LEFT_ALIGNMENT);}
    private static void gap(JPanel panel, int height) {panel.add(Box.createVerticalStrut(height));}
    private static final class Body extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        public Dimension getPreferredScrollableViewportSize(){return new Dimension(440,400);}
        public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction){return 20;}
        public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction){return Math.max(20,r.height-20);}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return false;}
    }
}
