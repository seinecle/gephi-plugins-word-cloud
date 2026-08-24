package org.gephi.plugins.aiassistant;

import org.openide.modules.ModuleInstall;

public final class Installer extends ModuleInstall {
    @Override public void restored(){AssistantApplication.getDefault();}
    @Override public void close(){AssistantApplication.getDefault().close();}
    @Override public boolean closing(){close();return true;}
}
