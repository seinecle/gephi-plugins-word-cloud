package org.gephi.plugins.aiassistant.agent;

import java.util.concurrent.atomic.AtomicReference;
import org.gephi.plugins.aiassistant.provider.CancellationToken;

public final class AgentSession {
    private final String workspaceId; private volatile Conversation conversation = new Conversation(); private final AtomicReference<CancellationToken> active = new AtomicReference<>();
    public AgentSession(String workspaceId) { this.workspaceId = workspaceId; }
    public String workspaceId() { return workspaceId; } public Conversation conversation() { return conversation; }
    public void newConversation() { if (active.get() != null) throw new IllegalStateException("A prompt is active"); conversation = new Conversation(); }
    public boolean begin(CancellationToken token) { return active.compareAndSet(null, token); }
    public void end(CancellationToken token) { active.compareAndSet(token, null); }
    public boolean isBusy() { return active.get() != null; }
    public void cancel() { CancellationToken token = active.get(); if (token != null) token.cancel(); }
}
