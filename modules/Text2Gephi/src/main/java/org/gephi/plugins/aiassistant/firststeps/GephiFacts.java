package org.gephi.plugins.aiassistant.firststeps;

import org.gephi.graph.api.Column;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphController;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.GraphView;
import org.gephi.graph.api.Node;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.openide.util.Lookup;

/** Snapshot for one inspection. Never retain node names or group values here. */
public record GephiFacts(Workspace workspace, int nodes, int edges, int visibleNodes, int visibleEdges,
                         String direction, boolean filtered, int version, GraphView view,
                         boolean communities, boolean labels) {
    public static Workspace current() {
        ProjectController controller = Lookup.getDefault().lookup(ProjectController.class);
        return controller == null ? null : controller.getCurrentWorkspace();
    }

    public static GraphModel model(Workspace workspace) {
        return Lookup.getDefault().lookup(GraphController.class).getGraphModel(workspace);
    }

    /** Inspect off the UI thread, once per refresh, never inside a layout iteration. */
    public static GephiFacts inspect(Workspace workspace) {
        if (workspace == null) {
            return new GephiFacts(null, 0, 0, 0, 0, "none", false, 0, null, false, false);
        }
        GraphModel model = model(workspace);
        Graph graph = model.getGraph();
        graph.readLock();
        try {
            Graph visible = model.getGraphVisible();
            String direction = graph.isMixed() ? "mixed" : graph.isDirected() ? "directed" : "undirected";
            boolean labels = false;
            boolean assigned = false;
            if (visible.getNodeCount() > 0 && GuideChoices.withinLimits(visible.getNodeCount(), visible.getEdgeCount())) {
                Column groups = model.getNodeTable().getColumn("modularity_class");
                assigned = groups != null;
                for (Node node : visible.getNodes().toArray()) {
                    if (assigned && node.getAttribute(groups) == null) assigned = false;
                    if (!labels && node.getLabel() != null && !node.getLabel().isBlank()) labels = true;
                    if (labels && !assigned) break;
                }
            }
            return new GephiFacts(workspace, graph.getNodeCount(), graph.getEdgeCount(), visible.getNodeCount(),
                    visible.getEdgeCount(), direction, !visible.getView().isMainView(), graph.getVersion(),
                    visible.getView(), assigned, labels);
        } finally {
            graph.readUnlock();
        }
    }

    public boolean matchesCurrent() {
        return workspace == current();
    }

    /** Version and view identity only. No graph traversal or read lock on the EDT. */
    boolean unchanged() {
        if (!matchesCurrent()) return false;
        if (workspace == null) return true;
        GraphModel model = model(workspace);
        return model.getGraph().getVersion() == version && model.getVisibleView() == view;
    }

    public boolean usable() {
        return nodes > 0 && visibleNodes > 0;
    }
}
