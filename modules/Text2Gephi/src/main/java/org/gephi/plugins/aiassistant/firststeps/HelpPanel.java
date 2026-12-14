package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import org.gephi.firststeps.Workflow;

/** Contextual, read-only help. Opening help never executes a graph action. */
final class HelpPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private final FirstStepsStyle style = new FirstStepsStyle();
    private final JPanel content = new Body();
    private final JButton close = new JButton(I18n.text("ui.help.return"));

    HelpPanel(Workflow.Step step, String locale, List<String> options, String summary) {
        this(step, locale, options, summary, step.copy(locale).text());
    }

    HelpPanel(Workflow.Step step, String locale, List<String> options, String summary, String currentInstructions) {
        super(new BorderLayout());setBackground(style.surface);
        setBorder(BorderFactory.createEmptyBorder(20,20,16,20));
        JTextArea title = text(step.copy(locale).title(),20,true,style.ink);
        title.setBorder(BorderFactory.createEmptyBorder(0,0,20,0));add(title,BorderLayout.NORTH);
        column(content);
        content.add(text(I18n.text("ui.help.know"),16,true,style.ink));gap(content,8);
        content.add(text(step.copy(locale).why(),14,false,style.ink));gap(content,22);
        content.add(text(I18n.text("ui.help.options"),16,true,style.ink));gap(content,8);
        content.add(text(options.isEmpty()?I18n.text("ui.help.noOptions"):"•  "+String.join("\n\n•  ",options),14,false,style.ink));gap(content,22);
        JPanel instructions = new JPanel();column(instructions);
        instructions.add(text(currentInstructions,14,false,style.ink));
        disclosure("ui.help.instructions",instructions);gap(content,6);
        JPanel network = new JPanel();column(network);
        network.add(text(summary,13,false,style.muted));
        disclosure("ui.help.network",network);gap(content,6);
        JPanel resources = new JPanel();column(resources);
        JButton source = new JButton(I18n.text(sourceLabel(step.provenance())));
        style.button(source,false);source.setForeground(style.accent);source.setHorizontalAlignment(SwingConstants.LEFT);
        source.setAlignmentX(LEFT_ALIGNMENT);source.setToolTipText(step.provenance());
        source.addActionListener(e->{
            try{org.openide.awt.HtmlBrowser.URLDisplayer.getDefault().showURL(java.net.URI.create(step.provenance()).toURL());}
            catch(Exception ex){JOptionPane.showMessageDialog(this,I18n.text("ui.help.link.error"),I18n.text("ui.help.title"),JOptionPane.WARNING_MESSAGE);}
        });
        resources.add(source);disclosure("ui.help.resources",resources);gap(content,8);
        JScrollPane scroll = new JScrollPane(content);scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(style.surface);scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter(){
            @Override public void componentResized(java.awt.event.ComponentEvent e){content.invalidate();instructions.invalidate();network.invalidate();resources.invalidate();content.revalidate();}
        });add(scroll,BorderLayout.CENTER);
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(16,0,0,0));
        style.button(close,true);close.setForeground(style.accent);footer.add(close);add(footer,BorderLayout.SOUTH);
        setPreferredSize(new Dimension(480,510));
    }

    void showDialog(Component owner) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(owner),I18n.text("ui.help.title"),Dialog.ModalityType.DOCUMENT_MODAL);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);dialog.setContentPane(this);
        dialog.getRootPane().setDefaultButton(close);close.addActionListener(e->dialog.dispose());
        dialog.getRootPane().registerKeyboardAction(e->dialog.dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        Rectangle screen=owner.getGraphicsConfiguration()==null?new Rectangle(0,0,1024,768):owner.getGraphicsConfiguration().getBounds();
        dialog.setSize(Math.min(dialog.getWidth(),screen.width-60),Math.min(dialog.getHeight(),screen.height-80));
        dialog.setLocationRelativeTo(owner);dialog.setVisible(true);
    }

    private JTextArea text(String value,float size,boolean bold,Color color) {
        JTextArea text=new FirstStepsStyle.WrappingText();style.text(text,size,bold,color);
        text.setText(value);text.setColumns(34);text.setFocusable(false);return text;
    }
    private void disclosure(String key,JPanel detail) {
        String caption=I18n.text(key);JToggleButton toggle=new JToggleButton("▸  "+caption);
        style.button(toggle,false);toggle.setHorizontalAlignment(SwingConstants.LEFT);
        toggle.getAccessibleContext().setAccessibleName(caption);toggle.setAlignmentX(LEFT_ALIGNMENT);
        toggle.setMaximumSize(new Dimension(Integer.MAX_VALUE,38));
        detail.setBorder(BorderFactory.createEmptyBorder(10,0,12,0));detail.setVisible(false);
        toggle.addActionListener(e->{
            detail.setVisible(toggle.isSelected());toggle.setText((toggle.isSelected()?"▾  ":"▸  ")+caption);content.revalidate();
            if(toggle.isSelected())SwingUtilities.invokeLater(()->detail.scrollRectToVisible(new Rectangle(0,0,detail.getWidth(),Math.min(300,detail.getHeight()))));
        });
        content.add(toggle);content.add(detail);
    }
    private static String sourceLabel(String source) {
        if(source.contains("networkx.org/"))return "ui.help.source.example";
        if(source.contains("vosviewer.com/"))return "ui.help.source.vosviewer";
        if(source.contains("/cowo/"))return "ui.help.source.cowo";
        if(source.contains("/sim/"))return "ui.help.source.table";
        if(source.startsWith("https://seinecle.github.io/gephi-tutorials/"))return "ui.help.source.tutorials";
        return "ui.help.source.generic";
    }
    private static void column(JPanel panel){panel.setOpaque(false);panel.setLayout(new BoxLayout(panel,BoxLayout.Y_AXIS));panel.setAlignmentX(LEFT_ALIGNMENT);}
    private static void gap(JPanel panel,int height){panel.add(Box.createVerticalStrut(height));}
    private static final class Body extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        public Dimension getPreferredScrollableViewportSize(){return new Dimension(440,350);}
        public int getScrollableUnitIncrement(Rectangle r,int orientation,int direction){return 20;}
        public int getScrollableBlockIncrement(Rectangle r,int orientation,int direction){return Math.max(20,r.height-20);}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return false;}
    }
}
