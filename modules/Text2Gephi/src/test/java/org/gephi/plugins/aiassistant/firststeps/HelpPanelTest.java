package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import org.gephi.firststeps.Workflow;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HelpPanelTest {
    @Test void helpShowsEveryOptionRatherThanRecommendingTheFirstChoice() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Workflow.Step step = I18n.workflow().step("start");
            List<String> options = step.choices().stream().map(c -> c.label(I18n.language())).toList();
            HelpPanel panel = new HelpPanel(step,I18n.language(),options,"Local network summary");
            List<JTextArea> texts = components(panel).stream().filter(c -> c instanceof JTextArea).map(c -> (JTextArea)c).toList();
            assertTrue(texts.stream().anyMatch(t -> t.getText().equals(step.copy(I18n.language()).why())));
            for (String option : options) assertTrue(texts.stream().anyMatch(t -> t.getText().contains(option)));
            assertTrue(texts.stream().noneMatch(t -> t.getText().contains("https://")));
            assertTrue(texts.stream().allMatch(t -> !t.isEditable() && !t.isFocusable()));
            // Options are informational, not additional graph-action buttons.
            for (String option : options) assertTrue(components(panel).stream().filter(c -> c instanceof AbstractButton).map(c -> (AbstractButton)c).noneMatch(b -> option.equals(b.getText())));
        });
    }
    @Test void instructionsCountsAndSourcesAreCollapsedUntilRequested() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Workflow.Step step = I18n.workflow().step("layout");
            HelpPanel panel = new HelpPanel(step,I18n.language(),List.of("Try","Skip"),"123 elements");
            List<JToggleButton> toggles = components(panel).stream().filter(c -> c instanceof JToggleButton).map(c -> (JToggleButton)c).toList();
            assertEquals(3,toggles.size());assertTrue(toggles.stream().noneMatch(AbstractButton::isSelected));
            for(JToggleButton toggle: toggles) {toggle.doClick();assertTrue(toggle.isSelected());}
            assertTrue(components(panel).stream().filter(c -> c instanceof JTextArea).map(c -> (JTextArea)c).anyMatch(t -> t.getText().equals("123 elements") && t.getParent().isVisible()));
            assertTrue(components(panel).stream().filter(c -> c instanceof JButton).map(c -> (JButton)c).anyMatch(b -> step.provenance().equals(b.getToolTipText())));
        });
    }
    @Test void examplesHaveAnAccuratelyNamedSource() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            HelpPanel panel = new HelpPanel(I18n.workflow().step("example"),I18n.language(),List.of(),"No network");
            assertTrue(components(panel).stream().filter(c -> c instanceof JButton).map(c -> (JButton)c).anyMatch(b -> b.getText().equals(I18n.text("ui.help.source.example"))));
        });
    }
    private static List<Component> components(Container parent) {
        List<Component> result = new ArrayList<>();
        for(Component c:parent.getComponents()){result.add(c);if(c instanceof Container child)result.addAll(components(child));}
        return result;
    }
}
