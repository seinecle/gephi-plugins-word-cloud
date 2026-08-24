package org.gephi.plugins.aiassistant.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.EventQueue;
import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.gephi.plugins.aiassistant.AssistantApplication;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.junit.jupiter.api.Test;

class AssistantTopComponentTest {
    @Test
    void opensAndClosesOnTheEdtWithoutBlockingIt() throws Exception {
        AtomicReference<AssistantTopComponent> component = new AtomicReference<>();
        long started = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(EventQueue.isDispatchThread());
            AssistantTopComponent topComponent = new AssistantTopComponent();
            component.set(topComponent);
            topComponent.componentOpened();
            assertSettingsTextWraps(topComponent);
            topComponent.componentClosed();
        });
        assertFalse(component.get().isOpened());
        assertTrue((System.nanoTime() - started) / 1_000_000 < 5000, "TopComponent construction must not perform network or long graph work");
        AssistantApplication.getDefault().close();
    }

    @Test void toolResultsAreHiddenFromConversationUnlessDebugIsEnabled() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ConversationPanel panel=new ConversationPanel();
            List<ChatMessage> history=List.of(ChatMessage.user("hello"),ChatMessage.tool("call-1","{\"status\":\"success\"}"));
            panel.showConversation(history,false);
            int withoutDebug=messageComponentCount(panel);
            panel.showConversation(history,true);
            assertTrue(messageComponentCount(panel)>withoutDebug);
        });
    }

    @Test void progressIndicatorTracksWorkAndStopsCleanly() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ProgressPanel progress=new ProgressPanel();
            assertFalse(progress.isVisible());
            progress.start();
            assertTrue(progress.isVisible());
            assertTrue(progress.isRunning());
            String thinking=progress.statusText();
            progress.runningTool("filter_by_degree");
            assertTrue(progress.statusText().contains("filter_by_degree"));
            assertFalse(thinking.equals(progress.statusText()));
            progress.stop();
            assertFalse(progress.isVisible());
            assertFalse(progress.isRunning());
        });
    }

    private static int messageComponentCount(ConversationPanel panel) {
        JScrollPane scroll=(JScrollPane)panel.getComponent(0);
        return ((JPanel)scroll.getViewport().getView()).getComponentCount();
    }

    private static void assertSettingsTextWraps(Container root) {
        for(Component component:root.getComponents()) {
            if(component instanceof SettingsPanel settings) {
                List<Component> descendants=new java.util.ArrayList<>();
                collect(settings,descendants);
                assertTrue(descendants.stream().filter(JTextArea.class::isInstance).map(JTextArea.class::cast).allMatch(JTextArea::getLineWrap));
                assertTrue(descendants.stream().filter(JScrollPane.class::isInstance).map(JScrollPane.class::cast).anyMatch(scroll->scroll.getHorizontalScrollBarPolicy()==JScrollPane.HORIZONTAL_SCROLLBAR_NEVER));
            }
            if(component instanceof Container container)assertSettingsTextWraps(container);
        }
    }

    private static void collect(Container root,List<Component> result) {
        for(Component component:root.getComponents()) { result.add(component); if(component instanceof Container container)collect(container,result); }
    }
}
