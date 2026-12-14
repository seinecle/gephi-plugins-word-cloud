package org.gephi.plugins.aiassistant.firststeps;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.gephi.firststeps.Workflow;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.GraphView;
import org.gephi.graph.api.Node;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openide.util.Lookup;

import static org.junit.jupiter.api.Assertions.*;

class GuideChoicesTest {
    private final Workflow workflow = Workflow.load();
    private final ProjectController projects = Lookup.getDefault().lookup(ProjectController.class);
    private Workspace workspace;
    private GraphModel model;
    private Graph graph;

    @BeforeEach void open() {
        projects.newProject();
        workspace = projects.getCurrentWorkspace();
        model = GephiFacts.model(workspace);
        graph = model.getGraph();
    }

    @AfterEach void close() {
        projects.closeCurrentProject();
    }

    private Node add(String id) {
        Node node = model.factory().newNode(id);
        graph.addNode(node);
        return node;
    }

    private List<String> options(String step) {
        return GuideChoices.available(workflow.step(step), GephiFacts.inspect(workspace))
                .stream().map(Workflow.Choice::id).toList();
    }

    private GephiActions.Result size(String action) throws Exception {
        return GephiActions.execute(action, GephiFacts.inspect(workspace), new CancellationToken(), s -> {}, null, false);
    }

    @Test void arrowsChangeTheAvailableQuestionsAndTheirAnswers() throws Exception {
        Node alice = add("Alice");
        Node bob = add("Bob");
        Node cara = add("Cara");
        graph.addEdge(model.factory().newEdge(alice, bob, 0, 100, true));
        graph.addEdge(model.factory().newEdge(cara, bob, true));
        assertEquals(List.of("total", "incoming", "outgoing", "skip"), options("sizes"));
        GephiActions.Result incoming = size("inDegree");
        assertEquals("inDegree / 0–2", incoming.detail());
        assertEquals(I18n.text("ui.count.largest", I18n.text("ui.count.inDegree"), 2, "Bob"), incoming.observation());
        assertTrue(bob.size() > alice.size());
        assertEquals(I18n.text("ui.count.tie", I18n.text("ui.count.outDegree"), 1, 2), size("outDegree").observation());
        assertEquals(alice.size(), cara.size());
        assertTrue(alice.size() > bob.size());
        graph.addEdge(model.factory().newEdge(alice, cara, false));
        assertEquals(List.of("total", "skip"), options("sizes"));
        assertEquals(List.of("skip"), options("communities"));
        assertEquals("DIRECTED_GRAPH_REQUIRED", assertThrows(IllegalStateException.class, () -> size("inDegree")).getMessage());
    }

    @Test void countsUseOnlyVisibleElementsAndNeverInventAUniqueWinner() throws Exception {
        Node a = add("a");
        Node b = add("b");
        Node c = add("c");
        graph.addEdge(model.factory().newEdge(a, b, false));
        graph.addEdge(model.factory().newEdge(a, c, false));
        assertEquals(List.of("total", "skip"), options("sizes"));
        assertEquals(List.of("spacing", "skip"), options("readability"));
        a.setLabel("Name\nwith control");
        assertEquals(List.of("labels", "spacing", "skip"), options("readability"));
        assertEquals(I18n.text("ui.count.maximum", I18n.text("ui.count.degree"), 2), size("degree").observation());
        a.setLabel("A {0}");
        assertTrue(size("degree").observation().contains("A {0}"));
        float previous = c.size();
        GephiFacts before = GephiFacts.inspect(workspace);
        GraphView view = model.createView(n -> n != c, e -> e.getTarget() != c);
        model.setVisibleView(view);
        try {
            assertFalse(before.unchanged());
            GephiActions.Result equal = size("degree");
            assertEquals(I18n.text("ui.count.equal", I18n.text("ui.count.degree"), 1), equal.observation());
            assertEquals(18, a.size());
            assertEquals(18, b.size());
            assertEquals(previous, c.size());
        } finally {
            model.setVisibleView(graph.getView());
            model.destroyView(view);
        }
    }

    @Test void reusingGroupsRequiresCompleteVisibleAssignmentsEvenAfterAnEdit() {
        Node a = add("a");
        Node b = add("b");
        graph.addEdge(model.factory().newEdge(a, b, false));
        assertEquals(List.of("compute", "skip"), options("communities"));
        var column = model.getNodeTable().addColumn("modularity_class", Integer.class);
        a.setAttribute(column, 1);
        assertEquals(List.of("compute", "skip"), options("communities"));
        b.setAttribute(column, 2);
        assertEquals(List.of("compute", "reuse", "skip"), options("communities"));
        GephiFacts old = GephiFacts.inspect(workspace);
        var originalColor = a.getColor();
        b.setAttribute(column, null);
        assertThrows(IllegalStateException.class, () -> GephiActions.execute("reuseCommunities", old,
                new CancellationToken(), s -> {}, null, false));
        assertEquals(originalColor, a.getColor());
    }

    @Test void skipAndRecoveryRemainAvailableWithNoLinksOrWhenOverTheLimit() {
        add("only");
        assertEquals(List.of("skip"), options("sizes"));
        assertEquals(List.of("skip"), options("communities"));
        assertEquals(List.of("run", "skip"), options("layout"));
        assertEquals("NO_VISIBLE_LINKS", assertThrows(IllegalStateException.class, () -> size("degree")).getMessage());
        GephiFacts large = new GephiFacts(workspace, 5001, 25001, 5001, 25001, "directed",
                false, 1, graph.getView(), true, true);
        assertNull(GuideChoices.blocked("reuseCommunities", large));
        assertEquals("USE_NATIVE_STATISTICS_FOR_LARGE_GRAPH", GuideChoices.blocked("communities", large));
        assertEquals("USE_NATIVE_LAYOUT_FOR_LARGE_GRAPH", GuideChoices.blocked("layout", large));
        assertTrue(GuideChoices.withinLimits(25000, 250000));
        assertFalse(GuideChoices.withinLimits(25001, 1));
        assertFalse(GuideChoices.withinLimits(1, 250001));
        for (String step : List.of("layout", "sizes", "communities", "readability", "export")) {
            assertEquals(List.of("skip"), GuideChoices.available(workflow.step(step), GephiFacts.inspect(null))
                    .stream().map(Workflow.Choice::id).toList());
        }
    }

    @Test void everyLanguageHasSpecificHelpAndCompleteResultMessages() {
        Locale original = Locale.getDefault();
        try {
            for (String language : Workflow.LANGUAGES) {
                Locale.setDefault(Locale.forLanguageTag(language));
                Set<String> explanations = new HashSet<>();
                for (Workflow.Step step : workflow.steps()) {
                    assertTrue(explanations.add(step.copy(language).why()), language + " / " + step.id());
                }
                assertEquals("discover", workflow.step("create").choices().get(0).id());
                String example = workflow.step("example").copy(language).why();
                assertTrue(example.contains("Valjean") && example.contains("36"));
                for (String kind : List.of("inDegree", "outDegree", "degree")) {
                    String metric = I18n.text("ui.count." + kind);
                    String text = I18n.text("ui.count.largest", metric, 36, "Valjean");
                    assertTrue(text.contains(metric) && text.contains("Valjean") && text.contains("36"));
                    assertFalse(text.contains("{"));
                }
            }
        } finally {
            Locale.setDefault(original);
        }
    }
}
