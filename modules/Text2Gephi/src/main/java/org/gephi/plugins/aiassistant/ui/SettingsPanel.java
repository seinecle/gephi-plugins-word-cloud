package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.net.URI;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JList;
import javax.swing.Scrollable;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import org.gephi.plugins.aiassistant.AssistantApplication;
import org.gephi.plugins.aiassistant.AssistantSettings;
import org.gephi.plugins.aiassistant.agent.ResponseVerbosity;
import org.gephi.plugins.aiassistant.provider.ProviderConfiguration;
import org.gephi.plugins.aiassistant.provider.ReasoningEffort;

public final class SettingsPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final AssistantApplication app;
    private final JComboBox<ProviderConfiguration.Kind> provider = new JComboBox<>(ProviderConfiguration.Kind.values());
    private final JTextField model = new JTextField(28);
    private final JComboBox<ResponseVerbosity> verbosity = new JComboBox<>(ResponseVerbosity.values());
    private final JComboBox<ReasoningEffort> reasoning = new JComboBox<>(ReasoningEffort.values());
    private final JTextField base = new JTextField(28);
    private final JTextField organization = new JTextField(28);
    private final JTextField project = new JTextField(28);
    private final JPasswordField key = new JPasswordField(28);
    private final JSpinner timeout = new JSpinner(new SpinnerNumberModel(120, 5, 600, 5));
    private final JSpinner cycles = new JSpinner(new SpinnerNumberModel(12, 1, 50, 1));
    private final JSpinner sampleNodes = new JSpinner(new SpinnerNumberModel(20, 0, 500, 5));
    private final JSpinner sampleEdges = new JSpinner(new SpinnerNumberModel(20, 0, 1000, 5));
    private final JSpinner resultSize = new JSpinner(new SpinnerNumberModel(24000, 1000, 200000, 1000));
    private final JSpinner snapshotLimit = new JSpinner(new SpinnerNumberModel(500000L, 1000L, 100000000L, 1000L));
    private final JSpinner mcpPort = new JSpinner(new SpinnerNumberModel(8765, 1024, 65535, 1));
    private final JCheckBox snapshot = new JCheckBox(I18n.t("settings.snapshot"));
    private final JCheckBox mcp = new JCheckBox(I18n.t("settings.mcp"));
    private final JCheckBox externalConfirmations = new JCheckBox(I18n.t("settings.externalConfirmations"));
    private final JCheckBox debug = new JCheckBox(I18n.t("settings.debug"));
    private final JTextArea status = wrappedText(" ", 2);
    private Runnable settingsApplied = () -> { };

    public SettingsPanel(AssistantApplication app) {
        super(new BorderLayout());
        this.app = app;
        JPanel form = new SettingsForm();
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(3, 4, 3, 4);
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 0;
        constraints.gridy = 0;
        row(form, constraints, I18n.t("settings.provider"), provider);
        row(form, constraints, I18n.t("settings.model"), model);
        row(form, constraints, I18n.t("settings.verbosity"), verbosity);
        row(form, constraints, I18n.t("settings.reasoning"), reasoning);
        row(form, constraints, I18n.t("settings.baseUrl"), base);
        row(form, constraints, I18n.t("settings.organization"), organization);
        row(form, constraints, I18n.t("settings.project"), project);
        row(form, constraints, I18n.t("settings.apiKey"), key);
        row(form, constraints, I18n.t("settings.timeout"), timeout);
        row(form, constraints, I18n.t("settings.cycles"), cycles);
        row(form, constraints, I18n.t("settings.sampleNodes"), sampleNodes);
        row(form, constraints, I18n.t("settings.sampleEdges"), sampleEdges);
        row(form, constraints, I18n.t("settings.resultSize"), resultSize);
        row(form, constraints, "", snapshot);
        row(form, constraints, I18n.t("settings.snapshotLimit"), snapshotLimit);
        row(form, constraints, "", mcp);
        row(form, constraints, I18n.t("settings.mcpPort"), mcpPort);
        row(form, constraints, "", externalConfirmations);
        row(form, constraints, "", debug);

        JPanel actions = new JPanel(new GridLayout(0, 2, 4, 4));
        JButton save = new JButton(I18n.t("settings.save"));
        JButton delete = new JButton(I18n.t("settings.deleteKey"));
        JButton test = new JButton(I18n.t("settings.test"));
        JButton copyUrl = new JButton(I18n.t("settings.copyUrl"));
        JButton copyConfig = new JButton(I18n.t("settings.copyConfig"));
        JButton regenerate = new JButton(I18n.t("settings.regenerateToken"));
        actions.add(save);
        actions.add(delete);
        actions.add(test);
        actions.add(copyUrl);
        actions.add(copyConfig);
        actions.add(regenerate);
        constraints.gridx = 0;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        form.add(actions, constraints);
        constraints.gridy++;
        form.add(status, constraints);
        JTextArea privacy = wrappedText(I18n.t("settings.privacy"), 6);
        constraints.gridy++;
        form.add(privacy, constraints);
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        add(formScroll, BorderLayout.CENTER);

        verbosity.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus) {
                Component component=super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value instanceof ResponseVerbosity level)setText(I18n.t("verbosity."+level.name().toLowerCase(java.util.Locale.ROOT)));
                return component;
            }
        });
        reasoning.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list,Object value,int index,boolean selected,boolean focus) {
                Component component=super.getListCellRendererComponent(list,value,index,selected,focus);
                if(value instanceof ReasoningEffort level)setText(I18n.t("reasoning."+level.name().toLowerCase(java.util.Locale.ROOT)));
                return component;
            }
        });
        load();
        provider.addActionListener(event -> defaultsForProvider());
        save.addActionListener(event -> save());
        delete.addActionListener(event -> deleteKey());
        test.addActionListener(event -> test());
        copyUrl.addActionListener(event -> copy(app.mcp().isRunning() ? app.mcp().url() : I18n.t("settings.mcpStopped")));
        copyConfig.addActionListener(event -> copyConfig());
        regenerate.addActionListener(event -> regenerateToken());
    }

    private static void row(JPanel panel, GridBagConstraints constraints, String label, java.awt.Component field) {
        constraints.gridx = 0;
        constraints.gridwidth = 1;
        constraints.weightx = 0;
        panel.add(new JLabel(label), constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        panel.add(field, constraints);
        constraints.gridy++;
    }

    public void load() {
        AssistantSettings settings = app.settings();
        provider.setSelectedItem(settings.provider());
        model.setText(settings.model());
        verbosity.setSelectedItem(settings.responseVerbosity());
        reasoning.setSelectedItem(settings.reasoningEffort());
        base.setText(settings.baseUri().toString());
        organization.setText(settings.organization());
        project.setText(settings.project());
        timeout.setValue(settings.timeoutSeconds());
        cycles.setValue(settings.maxCycles());
        sampleNodes.setValue(settings.maxSampleNodes());
        sampleEdges.setValue(settings.maxSampleEdges());
        resultSize.setValue(settings.maxResultCharacters());
        snapshot.setSelected(settings.autoSnapshot());
        snapshotLimit.setValue(settings.snapshotElementLimit());
        mcp.setSelected(settings.mcpEnabled());
        mcpPort.setValue(settings.mcpPort());
        externalConfirmations.setSelected(settings.externalConfirmations());
        debug.setSelected(settings.debug());
        key.setText("");
        updateProviderFields();
        status.setText(app.mcp().isRunning() ? I18n.t("settings.mcpRunning", app.mcp().url()) : I18n.t("settings.mcpStopped"));
    }

    private boolean save() {
        try {
            if (app.isBusy()) throw new IllegalStateException(I18n.t("settings.stopBeforeSave"));
            if (model.getText().isBlank()) throw new IllegalArgumentException(I18n.t("settings.modelRequired"));
            AssistantSettings settings = app.settings();
            settings.provider((ProviderConfiguration.Kind) provider.getSelectedItem());
            settings.model(model.getText().strip());
            settings.responseVerbosity((ResponseVerbosity) verbosity.getSelectedItem());
            settings.reasoningEffort((ReasoningEffort) reasoning.getSelectedItem());
            settings.baseUri(URI.create(base.getText().strip()).toString());
            settings.organization(organization.getText());
            settings.project(project.getText());
            settings.timeoutSeconds((Integer) timeout.getValue());
            settings.maxCycles((Integer) cycles.getValue());
            settings.maxSampleNodes((Integer) sampleNodes.getValue());
            settings.maxSampleEdges((Integer) sampleEdges.getValue());
            settings.maxResultCharacters((Integer) resultSize.getValue());
            settings.autoSnapshot(snapshot.isSelected());
            settings.snapshotElementLimit((Long) snapshotLimit.getValue());
            settings.mcpEnabled(mcp.isSelected());
            settings.mcpPort((Integer) mcpPort.getValue());
            settings.externalConfirmations(externalConfirmations.isSelected());
            settings.debug(debug.isSelected());
            char[] secret = key.getPassword();
            try {
                if (secret.length > 0) app.secrets().save(settings.secretId(), secret, "Text to Gephi " + settings.provider() + " API key");
            } finally {
                Arrays.fill(secret, '\0');
                key.setText("");
            }
            settings.onboardingComplete(true);
            app.applySettings();
            settingsApplied.run();
            status.setText(I18n.t("settings.saved"));
            return true;
        } catch (Exception exception) {
            status.setText(I18n.t("settings.error", exception.getMessage()));
            return false;
        }
    }

    public void onSettingsApplied(Runnable listener) {
        settingsApplied = listener == null ? () -> { } : listener;
    }

    private static JTextArea wrappedText(String text, int rows) {
        JTextArea area = new JTextArea(text, rows, 36);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(javax.swing.BorderFactory.createEmptyBorder(3, 3, 3, 3));
        return area;
    }

    private static final class SettingsForm extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        SettingsForm() { super(new GridBagLayout()); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction) { return Math.max(18,visible.height-18); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private void deleteKey() {
        app.secrets().delete(app.settings().secretId());
        key.setText("");
        status.setText(I18n.t("settings.keyDeleted"));
    }

    private void test() {
        if (!save()) return;
        status.setText(I18n.t("settings.testing"));
        app.testConnection(null).whenComplete((result, error) -> SwingUtilities.invokeLater(() ->
                status.setText(error == null ? I18n.t("settings.connected", result) : I18n.t("settings.error", root(error)))));
    }

    private void defaultsForProvider() {
        ProviderConfiguration.Kind kind = (ProviderConfiguration.Kind) provider.getSelectedItem();
        if (kind == null) return;
        if (kind == ProviderConfiguration.Kind.OPENAI) {
            base.setText("https://api.openai.com/v1/");
            if (model.getText().isBlank()) model.setText("gpt-5-mini");
        } else if (kind == ProviderConfiguration.Kind.ANTHROPIC) {
            base.setText("https://api.anthropic.com/v1/");
            if (model.getText().isBlank()) model.setText("claude-sonnet-4-5");
        }
        updateProviderFields();
    }

    private void updateProviderFields() {
        boolean openAi = provider.getSelectedItem() == ProviderConfiguration.Kind.OPENAI;
        organization.setEnabled(openAi);
        project.setEnabled(openAi);
    }

    private void regenerateToken() {
        char[] token = app.mcp().regenerateToken();
        Arrays.fill(token, '\0');
        status.setText(I18n.t("settings.tokenRegenerated"));
    }

    private void copyConfig() {
        if (!app.mcp().isRunning()) {
            status.setText(I18n.t("settings.mcpStopped"));
            return;
        }
        char[] token = app.mcp().token();
        try {
            copy("{\n  \"mcpServers\": {\n    \"text2gephi\": {\n      \"url\": \"" + app.mcp().url()
                    + "\",\n      \"headers\": {\"Authorization\": \"Bearer " + new String(token) + "\"}\n    }\n  }\n}");
        } finally {
            Arrays.fill(token, '\0');
        }
    }

    private void copy(String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        status.setText(I18n.t("settings.copied"));
    }

    private static String root(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
