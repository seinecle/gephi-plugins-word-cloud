package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.gephi.plugins.aiassistant.safety.SwingConfirmationService;
import org.gephi.plugins.aiassistant.provider.ChatMessage;

public final class ConversationPanel extends JPanel {
    private final JPanel messages=new JPanel();private final JScrollPane scroll;private JTextArea streaming;private final StringBuilder streamText=new StringBuilder();
    public ConversationPanel(){super(new BorderLayout());messages.setLayout(new BoxLayout(messages,BoxLayout.Y_AXIS));scroll=new JScrollPane(messages);scroll.setBorder(BorderFactory.createEmptyBorder());add(scroll,BorderLayout.CENTER);appendSystem(I18n.t("onboarding.intro"));}
    public void clearConversation(){messages.removeAll();streaming=null;streamText.setLength(0);appendSystem(I18n.t("conversation.new"));}
    public void showConversation(java.util.List<ChatMessage> history){showConversation(history,false);}
    public void showConversation(java.util.List<ChatMessage> history,boolean showActivity){messages.removeAll();streaming=null;streamText.setLength(0);if(history.isEmpty())appendSystem(I18n.t("conversation.new"));else for(ChatMessage message:history){switch(message.role()){case USER->appendUser(message.content());case ASSISTANT->{if(!message.content().isBlank())append(I18n.t("role.assistant"),message.content(),new Color(238,238,238));}case TOOL->{if(showActivity)appendSystem(message.content());}case SYSTEM->{}}}messages.revalidate();messages.repaint();scrollBottom();}
    public void appendUser(String text){append(I18n.t("role.user"),text,new Color(220,235,252));}
    public void beginAssistant(){streamText.setLength(0);streaming=append(I18n.t("role.assistant"),"",new Color(238,238,238));}
    public void appendAssistantDelta(String delta){if(streaming==null)beginAssistant();streamText.append(delta);streaming.setText(streamText.toString());scrollBottom();}
    public void finishAssistant(String text){if(streaming==null)append(I18n.t("role.assistant"),text,new Color(238,238,238));else if(streamText.isEmpty())streaming.setText(text);streaming=null;streamText.setLength(0);scrollBottom();}
    public void appendSystem(String text){append(I18n.t("role.system"),text,new Color(245,245,245));}
    public void appendError(String text){append(I18n.t("role.error"),text,new Color(255,225,225));}
    public void showConfirmation(SwingConfirmationService.Pending pending){var request=pending.request();JPanel card=new JPanel(new BorderLayout(6,6));card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(210,145,35)),BorderFactory.createEmptyBorder(8,8,8,8)));JTextArea text=area(I18n.t("confirmation.text",request.tool().title(),request.target(),request.reversible()?I18n.t("confirmation.reversible"):I18n.t("confirmation.notReversible"),request.arguments().toString()));text.setBackground(card.getBackground());card.add(text,BorderLayout.CENTER);JPanel buttons=new JPanel();JButton accept=new JButton(I18n.t("confirmation.accept")),refuse=new JButton(I18n.t("confirmation.refuse"));buttons.add(accept);buttons.add(refuse);card.add(buttons,BorderLayout.SOUTH);accept.addActionListener(e->{pending.accept();card.setVisible(false);});refuse.addActionListener(e->{pending.refuse();card.setVisible(false);});card.setAlignmentX(Component.LEFT_ALIGNMENT);messages.add(card);messages.add(Box.createVerticalStrut(6));messages.revalidate();scrollBottom();}
    private JTextArea append(String role,String text,Color color){JPanel card=new JPanel(new BorderLayout());card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,3,0,0,color.darker()),BorderFactory.createEmptyBorder(6,8,6,6)));JLabel label=new JLabel(role);label.setFont(label.getFont().deriveFont(Font.BOLD));JTextArea area=area(text);area.setBackground(card.getBackground());card.add(label,BorderLayout.NORTH);card.add(area,BorderLayout.CENTER);card.setAlignmentX(Component.LEFT_ALIGNMENT);messages.add(card);messages.add(Box.createVerticalStrut(6));messages.revalidate();scrollBottom();return area;}
    private static JTextArea area(String text){JTextArea a=new JTextArea(text);a.setEditable(false);a.setLineWrap(true);a.setWrapStyleWord(true);a.setOpaque(false);a.setBorder(BorderFactory.createEmptyBorder(3,0,0,0));return a;}
    private void scrollBottom(){SwingUtilities.invokeLater(()->scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum()));}
}
