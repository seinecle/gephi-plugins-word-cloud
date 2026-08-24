package org.gephi.plugins.aiassistant.agent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ConversationStore {
    private final Map<String, AgentSession> sessions = new ConcurrentHashMap<>();
    public AgentSession forWorkspace(String stableWorkspaceId) { return sessions.computeIfAbsent(stableWorkspaceId, AgentSession::new); }
    public void removeWorkspace(String stableWorkspaceId) { AgentSession removed = sessions.remove(stableWorkspaceId); if (removed != null) removed.cancel(); }
    public int size() { return sessions.size(); }
}
