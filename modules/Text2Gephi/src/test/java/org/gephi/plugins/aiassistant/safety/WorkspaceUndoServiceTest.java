package org.gephi.plugins.aiassistant.safety;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.gephi.graph.api.Edge;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphController;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.Node;
import org.gephi.graph.impl.GraphModelImpl;
import org.gephi.project.api.Project;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.junit.jupiter.api.Test;

class WorkspaceUndoServiceTest {
    @Test
    void restoreUsesWorkspaceIdentityAfterWorkspaceOrderChanges() {
        WorkspaceState state = new WorkspaceState();
        Workspace original = state.createWorkspace("Original", graph(2, true));
        state.current.set(original);
        ProjectController projects = state.controller();
        GraphController graphs = new GraphController() {
            @Override public GraphModel getGraphModel() { return state.models.get(state.current.get()); }
            @Override public GraphModel getGraphModel(Workspace workspace) { return state.models.get(workspace); }
        };
        WorkspaceUndoService undo = new WorkspaceUndoService(100, projects, graphs);

        assertTrue(undo.snapshot("remove nodes").created());
        Workspace snapshot = state.names.entrySet().stream().filter(entry -> entry.getValue().startsWith("[undo]")).map(Map.Entry::getKey).findFirst().orElseThrow();
        state.createWorkspace("Inserted later", graph(1, false));
        Graph modified = state.models.get(original).getGraph();
        modified.removeNode(modified.getNode("b"));
        state.current.set(original);

        var result = undo.restore();
        assertEquals("success", result.status().name().toLowerCase());
        assertEquals(2, result.data().get("nodes").getAsInt());
        assertEquals(1, result.data().get("edges").getAsInt());
        assertEquals("Original", state.names.get(state.current.get()));
        assertNotSame(original, state.current.get());
        assertTrue(state.deleted.contains(original));
        assertTrue(state.deleted.contains(snapshot));
        assertFalse(undo.available());
    }

    @Test
    void snapshotHonestlyReportsGraphSizeLimit() {
        WorkspaceState state = new WorkspaceState();
        Workspace original = state.createWorkspace("Large", graph(2, true));
        state.current.set(original);
        GraphController graphs = new GraphController() {
            @Override public GraphModel getGraphModel() { return state.models.get(original); }
            @Override public GraphModel getGraphModel(Workspace workspace) { return state.models.get(workspace); }
        };
        WorkspaceUndoService undo = new WorkspaceUndoService(2, state.controller(), graphs);
        UndoService.Snapshot result = undo.snapshot("test");
        assertFalse(result.created());
        assertTrue(result.message().contains("limit"));
    }

    private static GraphModel graph(int nodes, boolean edge) {
        GraphModel model = new GraphModelImpl();
        Node first = model.factory().newNode("a");
        model.getGraph().addNode(first);
        if (nodes > 1) {
            Node second = model.factory().newNode("b");
            model.getGraph().addNode(second);
            if (edge) model.getGraph().addEdge(model.factory().newEdge("e", first, second, 0, 1.0, true));
        }
        return model;
    }

    private static GraphModel copy(GraphModel source) {
        GraphModel target = new GraphModelImpl();
        for (Node node : source.getGraph().getNodes().toArray()) target.getGraph().addNode(target.factory().newNode(node.getId()));
        for (Edge edge : source.getGraph().getEdges().toArray()) {
            Node from = target.getGraph().getNode(edge.getSource().getId());
            Node to = target.getGraph().getNode(edge.getTarget().getId());
            target.getGraph().addEdge(target.factory().newEdge(edge.getId(), from, to, edge.getType(), edge.getWeight(), edge.isDirected()));
        }
        return target;
    }

    private static final class WorkspaceState implements InvocationHandler {
        private final AtomicInteger nextId = new AtomicInteger(10);
        private final AtomicReference<Workspace> current = new AtomicReference<>();
        private final Map<Workspace, String> names = new IdentityHashMap<>();
        private final Map<Workspace, GraphModel> models = new IdentityHashMap<>();
        private final Set<Workspace> deleted = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Project project = (Project) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Project.class}, WorkspaceState::objectDefaults);

        Workspace createWorkspace(String name, GraphModel model) {
            int id = nextId.getAndIncrement();
            Workspace workspace = (Workspace) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Workspace.class}, (proxy, method, arguments) -> {
                if (method.getDeclaringClass() == Object.class) return objectDefaults(proxy, method, arguments);
                return switch (method.getName()) {
                    case "getId" -> id;
                    case "getName" -> names.get(proxy);
                    case "getProject" -> project;
                    case "isOpen" -> proxy == current.get();
                    case "isClosed" -> proxy != current.get();
                    case "isInvalid" -> deleted.contains(proxy);
                    default -> defaultValue(method.getReturnType());
                };
            });
            names.put(workspace, name);
            models.put(workspace, model);
            return workspace;
        }

        ProjectController controller() {
            return (ProjectController) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{ProjectController.class}, this);
        }

        @Override
        public Object invoke(Object proxy, Method method, Object[] arguments) {
            if (method.getDeclaringClass() == Object.class) return objectDefaults(proxy, method, arguments);
            return switch (method.getName()) {
                case "getCurrentWorkspace" -> current.get();
                case "getCurrentProject" -> project;
                case "hasCurrentProject" -> true;
                case "duplicateWorkspace" -> createWorkspace(names.get((Workspace) arguments[0]), copy(models.get((Workspace) arguments[0])));
                case "renameWorkspace" -> { names.put((Workspace) arguments[0], (String) arguments[1]); yield null; }
                case "openWorkspace" -> { current.set((Workspace) arguments[0]); yield null; }
                case "deleteWorkspace" -> { Workspace workspace = (Workspace) arguments[0]; deleted.add(workspace); names.remove(workspace); models.remove(workspace); yield null; }
                default -> defaultValue(method.getReturnType());
            };
        }

        private static Object objectDefaults(Object proxy, Method method, Object[] arguments) {
            return switch (method.getName()) {
                case "equals" -> proxy == arguments[0];
                case "hashCode" -> System.identityHashCode(proxy);
                case "toString" -> "TestProxy@" + Integer.toHexString(System.identityHashCode(proxy));
                default -> null;
            };
        }

        private static Object defaultValue(Class<?> type) {
            if (!type.isPrimitive()) return null;
            if (type == boolean.class) return false;
            if (type == char.class) return '\0';
            return 0;
        }
    }
}
