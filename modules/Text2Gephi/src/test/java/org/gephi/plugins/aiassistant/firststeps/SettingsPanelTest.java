package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SettingsPanelTest {
    private static final String CUSTOM = "https://example.invalid/v1/intent";
    @Test void connectionAndAttributionStartCollapsed() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingsPanel panel = new SettingsPanel(IntentClient.DEFAULT_ENDPOINT, "");
            JTextField address = address(panel);
            assertFalse(address.getParent().isVisible());
            assertTrue(online(panel).isSelected());
            assertEquals(IntentClient.DEFAULT_ENDPOINT, panel.result().serviceUrl());
            assertTrue(components(panel).stream().filter(c -> c instanceof JTextArea)
                    .noneMatch(c -> ((JTextArea)c).getText().contains("https://")));
            for (String key : List.of("ui.settings.advanced", "ui.about")) {
                JToggleButton toggle = components(panel).stream().filter(c -> c instanceof JToggleButton && !(c instanceof JCheckBox))
                        .map(c -> (JToggleButton)c).filter(c -> I18n.text(key).equals(c.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
                assertFalse(toggle.isSelected());toggle.doClick();assertTrue(toggle.isSelected());
            }
            assertTrue(address.getParent().isVisible());
        });
    }
    @Test void disablingKeepsTheConfiguredAddressForLater() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingsPanel panel = new SettingsPanel(CUSTOM, IntentClient.DEFAULT_ENDPOINT);
            online(panel).doClick();
            assertFalse(address(panel).isEnabled());
            assertEquals("", panel.result().serviceUrl());
            assertEquals(CUSTOM, panel.result().rememberedUrl());
        });
    }
    @Test void reopeningOfflineDoesNotSilentlyEnableMessages() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingsPanel panel = new SettingsPanel("", CUSTOM);
            assertFalse(online(panel).isSelected());
            assertFalse(address(panel).isEnabled());
            assertEquals(CUSTOM, address(panel).getText());
            assertEquals("", panel.result().serviceUrl());
            online(panel).doClick();
            assertTrue(address(panel).isEnabled());
            assertEquals(CUSTOM, panel.result().serviceUrl());
        });
    }
    @Test void invalidOnlineAddressCannotBeApplied() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            SettingsPanel panel = new SettingsPanel(CUSTOM, "");
            for (String invalid : List.of("", "https://example.invalid/other", "http://example.invalid/v1/intent", "https:/v1/intent")) {
                address(panel).setText(invalid);
                assertThrows(IllegalArgumentException.class, panel::result);
            }
            online(panel).doClick();
            assertEquals("", panel.result().serviceUrl());
            assertEquals(CUSTOM, panel.result().rememberedUrl());
        });
    }
    @Test void offlineDraftIsPreservedAndCannotBeSubmitted() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FirstStepsPanel panel = new FirstStepsPanel();
            try {
                var url = FirstStepsPanel.class.getDeclaredField("serviceUrl");url.setAccessible(true);url.set(panel, "");
                var draftField = FirstStepsPanel.class.getDeclaredField("draft");draftField.setAccessible(true);
                JTextArea draft = (JTextArea)draftField.get(panel);draft.setText("Help me arrange this network");
                var submit = FirstStepsPanel.class.getDeclaredField("submit");submit.setAccessible(true);
                assertFalse(((JButton)submit.get(panel)).isEnabled());
                assertEquals("Help me arrange this network", draft.getText());
            } catch (ReflectiveOperationException ex) {throw new AssertionError(ex);}
            finally {panel.close();}
        });
    }
    private static JTextField address(SettingsPanel panel) {return components(panel).stream().filter(c -> c instanceof JTextField).map(c -> (JTextField)c).findFirst().orElseThrow();}
    private static JCheckBox online(SettingsPanel panel) {return components(panel).stream().filter(c -> c instanceof JCheckBox).map(c -> (JCheckBox)c).findFirst().orElseThrow();}
    private static List<Component> components(Container parent) {
        List<Component> result = new ArrayList<>();
        for(Component c:parent.getComponents()) {result.add(c);if(c instanceof Container child)result.addAll(components(child));}
        return result;
    }
}
