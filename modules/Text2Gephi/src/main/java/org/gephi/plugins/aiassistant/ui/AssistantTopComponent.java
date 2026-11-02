package org.gephi.plugins.aiassistant.ui;

import java.awt.BorderLayout;
import org.gephi.plugins.aiassistant.firststeps.FirstStepsPanel;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.windows.TopComponent;
import org.openide.util.NbBundle;

// Retained preferredID, action ID and module code name preserve upgrades/window placement.
@TopComponent.Description(preferredID="AssistantTopComponent",persistenceType=TopComponent.PERSISTENCE_ALWAYS)
@TopComponent.Registration(mode="properties",openAtStartup=false)
@ActionID(category="Window",id="org.gephi.plugins.aiassistant.ui.AssistantTopComponent")
@ActionReference(path="Menu/Window",position=1250)
@TopComponent.OpenActionRegistration(displayName="#CTL_AssistantAction",preferredID="AssistantTopComponent")
public final class AssistantTopComponent extends TopComponent {
    private FirstStepsPanel firstSteps;
    public AssistantTopComponent(){setName(NbBundle.getMessage(AssistantTopComponent.class,"CTL_AssistantTopComponent"));setToolTipText(NbBundle.getMessage(AssistantTopComponent.class,"HINT_AssistantTopComponent"));setLayout(new BorderLayout());}
    @Override public void componentOpened(){if(firstSteps==null){firstSteps=new FirstStepsPanel();add(firstSteps,BorderLayout.CENTER);}revalidate();}
    @Override public void componentClosed(){if(firstSteps!=null){firstSteps.close();remove(firstSteps);firstSteps=null;}}
}
