package org.gephi.plugins.aiassistant.firststeps;

import java.util.List;

import org.gephi.firststeps.Workflow;

/** The dock, Help, text suggestions and the worker share the same local prerequisites. */
final class GuideChoices {
    private GuideChoices() {}

    static boolean withinLimits(int nodes, int edges) {
        return nodes <= 25_000 && edges <= 250_000;
    }

    static List<Workflow.Choice> available(Workflow.Step step, GephiFacts facts) {
        return step.choices().stream().filter(c -> blocked(c.action(), facts) == null).toList();
    }

    /** Return a localizable reason, or null if the action can be attempted. */
    static String blocked(String action, GephiFacts facts) {
        if (action == null || action.startsWith("resource:")) return null;
        switch (action) {
            case "inspect", "import", "example", "newWorkspace" -> { return null; }
        }
        if (!facts.usable()) return "EMPTY_OR_HIDDEN_GRAPH";
        int nodes = facts.visibleNodes();
        int edges = facts.visibleEdges();
        if (!withinLimits(nodes, edges)) return "USE_NATIVE_CONTROLS_FOR_LARGE_GRAPH";
        return switch (action) {
            case "layout" -> nodes > 5_000 || edges > 50_000 ? "USE_NATIVE_LAYOUT_FOR_LARGE_GRAPH" : null;
            case "degree" -> edges == 0 ? "NO_VISIBLE_LINKS" : null;
            case "inDegree", "outDegree" -> {
                if (edges == 0) yield "NO_VISIBLE_LINKS";
                yield facts.direction().equals("directed") ? null : "DIRECTED_GRAPH_REQUIRED";
            }
            case "communities", "reuseCommunities" -> {
                if (edges == 0) yield "NO_VISIBLE_LINKS";
                if (facts.direction().equals("mixed")) yield "COMMUNITIES_REQUIRE_NONMIXED_EDGES";
                if (action.equals("reuseCommunities")) {
                    yield facts.communities() ? null : "NO_COMMUNITY_ASSIGNMENTS";
                }
                yield nodes > 2_500 || edges > 25_000 ? "USE_NATIVE_STATISTICS_FOR_LARGE_GRAPH" : null;
            }
            case "labels" -> facts.labels() ? null : "NO_VISIBLE_NAMES";
            case "spacing", "exportSvg", "exportPng" -> null;
            default -> "ACTION_NOT_ALLOWED";
        };
    }

    static String explanation(Workflow.Step step, GephiFacts facts, String locale) {
        String primary = switch (step.id()) {
            case "layout" -> "layout";
            case "sizes" -> "degree";
            case "communities" -> "communities";
            case "readability" -> "labels";
            case "export" -> "exportSvg";
            default -> null;
        };
        String reason = blocked(primary, facts);
        if (reason != null) {
            if (step.id().equals("communities") && blocked("reuseCommunities", facts) == null) {
                return I18n.text("ui.groups.reuseOnly");
            }
            return I18n.error(reason);
        }
        return switch (step.id()) {
            case "sizes" -> facts.direction().equals("directed") ? step.copy(locale).text() : I18n.text("ui.sizes.total");
            case "communities" -> facts.communities() ? step.copy(locale).text() : I18n.text("ui.groups.new");
            case "layout" -> facts.visibleEdges() == 0 ? I18n.text("ui.layout.noLinks") : step.copy(locale).text();
            default -> step.copy(locale).text();
        };
    }
}
