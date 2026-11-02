package org.gephi.plugins.aiassistant;

import org.openide.modules.ModuleInstall;

/** Beginner panel is lazy and local; legacy general chat/MCP is never started implicitly. */
public final class Installer extends ModuleInstall {
    @Override public void restored() { }
}
