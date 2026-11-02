package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

/** Panel-local styling: never changes Gephi's look and feel or global UI defaults. */
final class FirstStepsStyle {
    final Color surface, context, ink, muted, line, accent, hover, disabled;
    final Font body;

    FirstStepsStyle() {
        Color host = UIManager.getColor("Panel.background");
        boolean dark = host != null && luminance(host) < .35;
        surface = dark ? new Color(35, 39, 45) : new Color(250, 251, 253);
        context = dark ? new Color(44, 49, 57) : new Color(239, 243, 248);
        ink = dark ? new Color(235, 239, 245) : new Color(30, 41, 57);
        muted = dark ? new Color(177, 187, 202) : new Color(84, 99, 119);
        line = dark ? new Color(74, 84, 99) : new Color(203, 213, 226);
        accent = dark ? new Color(144, 188, 255) : new Color(38, 87, 167);
        hover = dark ? new Color(53, 65, 82) : new Color(231, 239, 251);
        disabled = dark ? new Color(146, 156, 171) : new Color(112, 124, 141);
        Font hostFont = UIManager.getFont("Label.font");
        body = (hostFont == null ? new Font(Font.DIALOG, Font.PLAIN, 14) : hostFont)
                .deriveFont(Font.PLAIN, Math.max(14f, hostFont == null ? 14f : hostFont.getSize2D()));
    }

    void text(JTextArea text, float size, boolean bold, Color color) {
        text.setFont(body.deriveFont(bold ? Font.BOLD : Font.PLAIN, size));
        text.setForeground(color);
        text.setBorder(BorderFactory.createEmptyBorder());
        text.setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    void button(AbstractButton button, boolean outlined) {
        button.setFont(body.deriveFont(13f));
        button.setForeground(ink);
        button.setBackground(surface);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setRolloverEnabled(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(9, 10, 9, 10));
        button.putClientProperty("firststeps.outlined", outlined);
        if (button instanceof JToggleButton) {
            button.setUI(new BasicToggleButtonUI() {
                @Override public void paint(Graphics g, JComponent c) {
                    paintSurface(g, (AbstractButton)c);
                    super.paint(g, c);
                }
                @Override protected void paintButtonPressed(Graphics g, AbstractButton b) {}
                @Override protected void paintText(Graphics g, AbstractButton b, Rectangle r, String s) {
                    paintCaption(g, b, r, s);
                }
            });
        } else {
            button.setUI(new BasicButtonUI() {
                @Override public void paint(Graphics g, JComponent c) {
                    paintSurface(g, (AbstractButton)c);
                    super.paint(g, c);
                }
                @Override protected void paintButtonPressed(Graphics g, AbstractButton b) {}
                @Override protected void paintText(Graphics g, AbstractButton b, Rectangle r, String s) {
                    paintCaption(g, b, r, s);
                }
            });
        }
        button.getModel().addChangeListener(e -> {
            Object label = button.getClientProperty("wrappedLabel");
            if (label instanceof JTextArea text) text.setForeground(button.isEnabled() ? ink : disabled);
            button.setCursor(Cursor.getPredefinedCursor(button.isEnabled() ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            button.repaint();
        });
    }

    private void paintCaption(Graphics g, AbstractButton b, Rectangle r, String s) {
        g.setColor(b.isEnabled() ? b.getForeground() : disabled);
        g.setFont(b.getFont());
        g.drawString(s, r.x, r.y + g.getFontMetrics().getAscent());
    }

    private void paintSurface(Graphics graphics, AbstractButton b) {
        Graphics2D g = (Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ButtonModel model = b.getModel();
        boolean outlined = Boolean.TRUE.equals(b.getClientProperty("firststeps.outlined"));
        boolean active = b.isEnabled() && (model.isRollover() || model.isSelected() || model.isPressed());
        g.setColor(active ? hover : outlined ? surface : context);
        g.fillRoundRect(1, 1, b.getWidth()-2, b.getHeight()-2, 10, 10);
        if (outlined || active) {
            g.setColor(active ? accent : line);
            if (model.isPressed() && model.isArmed()) g.setStroke(new BasicStroke(2));
            g.drawRoundRect(1, 1, b.getWidth()-3, b.getHeight()-3, 10, 10);
        }
        if (b.hasFocus() && b.isEnabled()) {
            g.setColor(accent);
            g.setStroke(new BasicStroke(2));
            g.drawRoundRect(3, 3, b.getWidth()-7, b.getHeight()-7, 8, 8);
        }
        g.dispose();
    }

    JButton choice(String caption, Runnable action) {
        JTextArea label = new WrappingText();
        label.setText(caption);
        label.setFocusable(false);
        text(label, body.getSize2D(), false, ink);
        JButton button = new JButton() {
            @Override public Dimension getPreferredSize() {
                Insets in = getInsets();
                int width = availableWidth(getParent(), 300);
                Dimension original = label.getSize();
                label.setSize(Math.max(1, width-in.left-in.right), Short.MAX_VALUE);
                int height = label.getPreferredSize().height;
                label.setSize(original);
                return new Dimension(width, Math.max(48, height+in.top+in.bottom));
            }
            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
            @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }
        };
        button(button, true);
        button.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        button.setLayout(new BorderLayout());
        button.add(label);
        button.putClientProperty("wrappedLabel", label);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.getAccessibleContext().setAccessibleName(caption);
        button.addActionListener(e -> action.run());
        // A child text view must preserve native press/release/drag/rollover semantics.
        MouseAdapter forward = new MouseAdapter() {
            private void send(MouseEvent e) { button.dispatchEvent(SwingUtilities.convertMouseEvent(label, e, button)); }
            @Override public void mousePressed(MouseEvent e) { send(e); }
            @Override public void mouseReleased(MouseEvent e) { send(e); }
            @Override public void mouseEntered(MouseEvent e) { send(e); }
            @Override public void mouseExited(MouseEvent e) { send(e); }
            @Override public void mouseDragged(MouseEvent e) { send(e); }
            @Override public void mouseMoved(MouseEvent e) { send(e); }
        };
        label.addMouseListener(forward);
        label.addMouseMotionListener(forward);
        return button;
    }

    static final class WrappingText extends JTextArea {
        private static final long serialVersionUID = 1L;
        WrappingText() {
            Font font = UIManager.getFont("Label.font");
            setFont((font == null ? new Font(Font.DIALOG, Font.PLAIN, 14) : font).deriveFont(14f));
            setEditable(false);
            setLineWrap(true);
            setWrapStyleWord(true);
            setOpaque(false);
            ((javax.swing.text.DefaultCaret)getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        }
        @Override public Dimension getPreferredSize() {
            Container parent = getParent();
            Dimension original = getSize();
            if (parent != null && !(parent instanceof AbstractButton) && parent.getWidth() > 0) {
                setSize(availableWidth(parent, 300), Short.MAX_VALUE);
            } else if (parent != null && !(parent instanceof AbstractButton)
                    && SwingUtilities.getAncestorOfClass(JViewport.class, this) != null) {
                setSize(availableWidth(parent, 300), Short.MAX_VALUE);
            }
            Dimension preferred = super.getPreferredSize();
            setSize(original);
            return preferred;
        }
        @Override public Dimension getMaximumSize() { return new Dimension(Integer.MAX_VALUE, getPreferredSize().height); }
        @Override public Dimension getMinimumSize() { return new Dimension(0, getPreferredSize().height); }
    }

    /** Measure from the viewport before BoxLayout allocates nested panels' bounds. */
    private static int availableWidth(Container parent, int fallback) {
        int padding = 0;
        for (Container c=parent; c!=null; c=c.getParent()) {
            if (c instanceof JViewport && c.getWidth()>0) return Math.max(1, c.getWidth()-padding);
            Insets in=c.getInsets();padding+=in.left+in.right;
        }
        if (parent==null || parent.getWidth()<=0) return fallback;
        Insets in=parent.getInsets();return Math.max(1,parent.getWidth()-in.left-in.right);
    }

    static double luminance(Color color) {
        return .2126*linear(color.getRed())+.7152*linear(color.getGreen())+.0722*linear(color.getBlue());
    }
    private static double linear(int channel) {
        double c = channel/255d;
        return c <= .04045 ? c/12.92 : Math.pow((c+.055)/1.055, 2.4);
    }

    Icon settingsIcon() {
        return new Icon() {
            public int getIconWidth() { return 18; }
            public int getIconHeight() { return 18; }
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(muted);
                g.setStroke(new BasicStroke(1.5f));
                g.translate(x+9, y+9);
                g.drawOval(-5, -5, 10, 10);
                g.drawOval(-2, -2, 4, 4);
                for (int i=0; i<8; i++) { g.drawLine(0, -5, 0, -8); g.rotate(Math.PI/4); }
                g.dispose();
            }
        };
    }
}
