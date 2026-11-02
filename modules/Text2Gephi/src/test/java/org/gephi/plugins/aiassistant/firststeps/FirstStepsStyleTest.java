package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FirstStepsStyleTest {
    @Test void lightAndDarkPalettesKeepTextReadableWithoutChangingHostDefaults() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Color original = UIManager.getColor("Panel.background");
            try {
                for (Color host : new Color[]{Color.WHITE, new Color(30,30,30)}) {
                    UIManager.put("Panel.background", host);
                    FirstStepsStyle style = new FirstStepsStyle();
                    assertEquals(host, UIManager.getColor("Panel.background"));
                    for (Color background : new Color[]{style.surface, style.context, style.hover}) {
                        assertTrue(contrast(style.ink, background) >= 4.5);
                        assertTrue(contrast(style.muted, background) >= 4.5);
                        assertTrue(contrast(style.accent, background) >= 4.5);
                    }
                    assertFalse(style.body.getFamily().equals(Font.MONOSPACED));
                }
            } finally { UIManager.put("Panel.background", original); }
        });
    }

    @Test void choiceHeightFollowsWrappingInsteadOfClippingAtFixedHeight() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FirstStepsStyle style = new FirstStepsStyle();
            JPanel parent = new JPanel();
            parent.setLayout(new BoxLayout(parent, BoxLayout.Y_AXIS));
            JButton button = style.choice("Ein bereits geöffnetes Netzwerk erkunden und seine Elemente und Verbindungen besser verstehen. ".repeat(3), () -> {});
            parent.add(button);
            parent.setSize(420, 1000);
            int wide = button.getPreferredSize().height;
            parent.setSize(190, 1000);
            int narrow = button.getPreferredSize().height;
            assertTrue(narrow > wide);
            assertTrue(narrow > 84, "Long translations must not have the old 84px ceiling");
            parent.doLayout();button.doLayout();
            JTextArea label = (JTextArea)button.getClientProperty("wrappedLabel");
            assertTrue(label.getHeight() >= label.getPreferredSize().height);
            Rectangle laidOut = label.getBounds();
            assertEquals(button.getPreferredSize().height, button.getMaximumSize().height);
            assertEquals(laidOut, label.getBounds(), "Measuring wrapping must not alter laid-out bounds");
        });
    }

    @Test void wrappedLabelPreservesNativeMouseAndKeyboardActivation() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AtomicInteger clicks = new AtomicInteger();
            FirstStepsStyle style = new FirstStepsStyle();
            JButton button = style.choice("Explore this network", clicks::incrementAndGet);
            button.setSize(260, 60);button.doLayout();
            JTextArea label = (JTextArea)button.getClientProperty("wrappedLabel");
            assertEquals("Explore this network", button.getAccessibleContext().getAccessibleName());
            assertFalse(label.isFocusable());assertTrue(button.isFocusable());
            mouse(label, MouseEvent.MOUSE_RELEASED, 5, 5);assertEquals(0, clicks.get());
            mouse(label, MouseEvent.MOUSE_PRESSED, 5, 5);
            mouse(label, MouseEvent.MOUSE_RELEASED, 5, 5);assertEquals(1, clicks.get());
            mouse(label, MouseEvent.MOUSE_PRESSED, 5, 5);
            mouse(label, MouseEvent.MOUSE_EXITED, -20, -20);
            mouse(label, MouseEvent.MOUSE_RELEASED, -20, -20);assertEquals(1, clicks.get());
            Action press = button.getActionMap().get("pressed"), release = button.getActionMap().get("released");
            assertNotNull(press);assertNotNull(release);
            press.actionPerformed(new java.awt.event.ActionEvent(button,0,""));
            release.actionPerformed(new java.awt.event.ActionEvent(button,0,""));assertEquals(2, clicks.get());
            button.setEnabled(false);
            assertEquals(style.disabled, label.getForeground());
            button.doClick();assertEquals(2, clicks.get());
        });
    }

    @Test void buttonRendersDistinctHoverPressedAndDisabledStates() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            FirstStepsStyle style = new FirstStepsStyle();JButton button = new JButton("Continue");style.button(button,true);button.setSize(180,44);
            int normal = pixel(button);button.getModel().setRollover(true);assertNotEquals(normal,pixel(button));
            button.getModel().setRollover(false);button.getModel().setArmed(true);button.getModel().setPressed(true);assertNotEquals(normal,pixel(button));
            button.getModel().setPressed(false);button.getModel().setArmed(false);button.setEnabled(false);assertEquals(normal,pixel(button));
        });
    }

    private static void mouse(JComponent target,int type,int x,int y) {
        target.dispatchEvent(new MouseEvent(target,type,System.currentTimeMillis(),0,x,y,1,false,MouseEvent.BUTTON1));
    }
    private static int pixel(JButton button) {
        BufferedImage image = new BufferedImage(180,44,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();button.paint(g);g.dispose();return image.getRGB(6,22);
    }
    private static double contrast(Color a,Color b) {
        double x=FirstStepsStyle.luminance(a),y=FirstStepsStyle.luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);
    }
}
