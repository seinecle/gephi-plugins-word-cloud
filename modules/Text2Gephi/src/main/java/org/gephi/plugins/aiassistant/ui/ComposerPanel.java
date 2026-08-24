package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;

public final class ComposerPanel extends JPanel {
    private final JTextArea input=new JTextArea(3,30);private final JButton send=new JButton(I18n.t("composer.send"));private final JButton stop=new JButton(I18n.t("composer.stop"));private Consumer<String> submit;private Runnable cancel;
    public ComposerPanel(){super(new BorderLayout(5,5));input.setLineWrap(true);input.setWrapStyleWord(true);input.setToolTipText(I18n.t("composer.placeholder"));add(new JScrollPane(input),BorderLayout.CENTER);JPanel buttons=new JPanel(new java.awt.GridLayout(2,1,3,3));buttons.add(send);buttons.add(stop);add(buttons,BorderLayout.EAST);stop.setEnabled(false);send.addActionListener(e->send());stop.addActionListener(e->{if(cancel!=null)cancel.run();});input.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER,0),"send");input.getActionMap().put("send",new AbstractAction(){@Override public void actionPerformed(java.awt.event.ActionEvent e){send();}});input.getInputMap().put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER,InputEvent.SHIFT_DOWN_MASK),"insert-break");}
    public void onSubmit(Consumer<String> submit){this.submit=submit;}public void onCancel(Runnable cancel){this.cancel=cancel;}
    public void busy(boolean value){send.setEnabled(!value);stop.setEnabled(value);input.setEnabled(!value);if(!value)input.requestFocusInWindow();}
    private void send(){String text=input.getText().strip();if(!text.isEmpty()&&submit!=null){input.setText("");submit.accept(text);}}
}
