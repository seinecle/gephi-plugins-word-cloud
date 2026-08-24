package org.gephi.plugins.aiassistant.tool.handlers;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.SwingUtilities;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphController;
import org.gephi.graph.api.GraphModel;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.openide.util.Lookup;

final class GephiAccess {
    private GephiAccess() { }
    static ProjectController projects() { ProjectController c = Lookup.getDefault().lookup(ProjectController.class); if (c == null) throw new IllegalStateException("Project service is unavailable"); return c; }
    static GraphController graphs() { GraphController c = Lookup.getDefault().lookup(GraphController.class); if (c == null) throw new IllegalStateException("Graph service is unavailable"); return c; }
    static Workspace workspace() { Workspace w = projects().getCurrentWorkspace(); if (w == null) throw new IllegalStateException("No workspace is open"); return w; }
    static GraphModel model() { GraphModel m = graphs().getGraphModel(workspace()); if (m == null) throw new IllegalStateException("No graph is open"); return m; }
    static Graph graph() { return model().getGraph(); }
    static <T> T onEdt(Callable<T> work) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) return work.call(); Object[] result = new Object[1]; Throwable[] error = new Throwable[1]; CountDownLatch done = new CountDownLatch(1);
        SwingUtilities.invokeLater(() -> { try { result[0] = work.call(); } catch (Throwable e) { error[0] = e; } finally { done.countDown(); } });
        if (!done.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Gephi's UI thread is unresponsive; restart Gephi if this persists");
        if (error[0] != null) { if (error[0] instanceof Exception e) throw e; throw new RuntimeException(error[0]); }
        @SuppressWarnings("unchecked") T cast = (T) result[0]; return cast;
    }
    static JsonElement json(Object value) { if (value == null) return JsonNull.INSTANCE; if (value instanceof Number n) return new JsonPrimitive(n); if (value instanceof Boolean b) return new JsonPrimitive(b); if (value instanceof Character c) return new JsonPrimitive(c); return new JsonPrimitive(String.valueOf(value)); }
    static ToolResultData ok(String message) { return new ToolResultData(new JsonObject(), message); }
    record ToolResultData(JsonObject data, String message) { }
}
