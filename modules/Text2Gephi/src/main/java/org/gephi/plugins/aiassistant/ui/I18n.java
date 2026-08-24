package org.gephi.plugins.aiassistant.ui;

import org.openide.util.NbBundle;
import org.gephi.plugins.aiassistant.AssistantApplication;

final class I18n { private I18n(){} static String t(String key,Object...args){return NbBundle.getMessage(AssistantApplication.class,key,args);} }
