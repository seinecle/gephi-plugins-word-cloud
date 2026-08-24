package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import org.gephi.plugins.aiassistant.AssistantApplication;
import org.gephi.plugins.aiassistant.agent.AgentEvent;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.gephi.project.api.WorkspaceListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.windows.TopComponent;
import org.openide.util.Lookup;

@TopComponent.Description(preferredID="AssistantTopComponent",persistenceType=TopComponent.PERSISTENCE_ALWAYS)
@TopComponent.Registration(mode="properties",openAtStartup=false)
@ActionID(category="Window",id="org.gephi.plugins.aiassistant.ui.AssistantTopComponent")
@ActionReference(path="Menu/Window",position=1250)
@TopComponent.OpenActionRegistration(displayName="#CTL_AssistantAction",preferredID="AssistantTopComponent")
public final class AssistantTopComponent extends TopComponent {
    private final AssistantApplication app=AssistantApplication.getDefault();private final ConversationPanel conversation=new ConversationPanel();private final ComposerPanel composer=new ComposerPanel();private final ProgressPanel progress=new ProgressPanel();private final ToolActivityPanel activity=new ToolActivityPanel();private final SettingsPanel settings=new SettingsPanel(app);private final JTabbedPane tabs=new JTabbedPane();private final JLabel provider=new JLabel();private final JSplitPane split=new JSplitPane(JSplitPane.VERTICAL_SPLIT,conversation,activity);private final int activityDividerSize=split.getDividerSize();
    private boolean workspaceListening;private final WorkspaceListener workspaceListener=new WorkspaceListener(){@Override public void initialize(Workspace workspace){}@Override public void select(Workspace workspace){SwingUtilities.invokeLater(this::showCurrentConversation);}@Override public void unselect(Workspace workspace){}@Override public void close(Workspace workspace){}@Override public void disable(){SwingUtilities.invokeLater(this::showCurrentConversation);}private void showCurrentConversation(){conversation.showConversation(app.currentConversation().messages(),app.settings().debug());}};
    public AssistantTopComponent(){setName(I18n.t("CTL_AssistantTopComponent"));setToolTipText(I18n.t("HINT_AssistantTopComponent"));setLayout(new BorderLayout());JPanel header=new JPanel(new FlowLayout(FlowLayout.LEFT,6,3));header.add(new JLabel(I18n.t("app.name")));header.add(provider);JButton settingsButton=new JButton(I18n.t("header.settings")),fresh=new JButton(I18n.t("header.newConversation"));header.add(settingsButton);header.add(fresh);add(header,BorderLayout.NORTH);JPanel chat=new JPanel(new BorderLayout(4,4));split.setResizeWeight(.82);split.setDividerLocation(420);chat.add(progress,BorderLayout.NORTH);chat.add(split,BorderLayout.CENTER);chat.add(composer,BorderLayout.SOUTH);tabs.addTab(I18n.t("tab.conversation"),chat);tabs.addTab(I18n.t("tab.settings"),settings);add(tabs,BorderLayout.CENTER);composer.onSubmit(this::submit);composer.onCancel(app::stop);settings.onSettingsApplied(this::applyDisplaySettings);settingsButton.addActionListener(e->{settings.load();tabs.setSelectedIndex(1);});fresh.addActionListener(e->{try{app.newConversation();conversation.clearConversation();activity.clear();}catch(Exception ex){conversation.appendError(ex.getMessage());}});refreshHeader();applyDisplaySettings();if(!app.settings().onboardingComplete())tabs.setSelectedIndex(1);}
    private void refreshHeader(){provider.setText(app.settings().provider()+" · "+app.settings().model());}
    private void submit(String prompt){tabs.setSelectedIndex(0);conversation.appendUser(prompt);conversation.beginAssistant();composer.busy(true);progress.start();app.send(prompt,this::event).whenComplete((text,error)->SwingUtilities.invokeLater(()->{composer.busy(false);progress.stop();if(error!=null)conversation.appendError(root(error));else conversation.finishAssistant(text);refreshHeader();}));}
    private void event(AgentEvent e){SwingUtilities.invokeLater(()->{boolean debug=app.settings().debug();if(debug)activity.event(e);switch(e.type()){case STARTED->progress.thinking();case TEXT_DELTA->{progress.writing();conversation.appendAssistantDelta(e.message());}case TOOL_STARTED->{progress.runningTool(e.toolName());if(debug)conversation.appendSystem(I18n.t("tool.started",e.toolName()));}case TOOL_SUCCEEDED->{progress.verifying();if(debug)conversation.appendSystem(I18n.t("tool.succeeded",e.toolName(),e.message()));}case METRICS->{if(debug)conversation.appendSystem(I18n.t("metrics.line",e.details().toString()));}case TOOL_FAILED,TOOL_REFUSED,TOOL_CANCELLED->conversation.appendError(I18n.t("tool.failed",e.toolName(),e.message()));default->{}}});}
    private void applyDisplaySettings(){boolean debug=app.settings().debug();if(debug){if(split.getBottomComponent()!=activity)split.setBottomComponent(activity);split.setDividerSize(activityDividerSize);split.setResizeWeight(.82);split.setDividerLocation(.82);}else{split.setBottomComponent(null);split.setDividerSize(0);split.setResizeWeight(1);activity.clear();}conversation.showConversation(app.currentConversation().messages(),debug);split.revalidate();split.repaint();}
    private static String root(Throwable e){Throwable x=e;while(x.getCause()!=null)x=x.getCause();return x.getMessage()==null?x.getClass().getSimpleName():x.getMessage();}
    @Override public void componentOpened(){app.confirmations().setPresenter(conversation::showConfirmation);ProjectController controller=Lookup.getDefault().lookup(ProjectController.class);if(controller!=null&&!workspaceListening){controller.addWorkspaceListener(workspaceListener);workspaceListening=true;}conversation.showConversation(app.currentConversation().messages(),app.settings().debug());}
    @Override public void componentClosed(){progress.stop();app.confirmations().setPresenter(null);ProjectController controller=Lookup.getDefault().lookup(ProjectController.class);if(controller!=null&&workspaceListening){controller.removeWorkspaceListener(workspaceListener);workspaceListening=false;}}
}
