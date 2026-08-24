package org.gephi.plugins.aiassistant.agent;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;

/** Selects a small, deterministic provider-facing tool catalogue. MCP still exposes the complete registry. */
public final class ToolSelectionPolicy {
    private static final Set<String> INSPECTION_CORE = Set.of("plugin_health", "get_graph_summary", "get_selection", "list_columns", "list_metric_capabilities");
    private static final List<CategoryWords> CATEGORIES = List.of(
            words("layout", "layout", "forceatlas", "fruchterman", "yifan", "noverlap", "expand", "expansion", "agrand", "etendre", "disposition", "spatial", "stabili", "coordonn", "ecart", "separ", "communaute", "community", "cluster", "groupe", "group"),
            words("statistics", "statistic", "statistique", "metrique", "metric", "rank", "classement", "plus eleve", "plus faible", "maximum", "minimum", "modular", "degree", "degre", "weighted", "pondere", "pagerank", "central", "component", "composante", "communaute", "community", "cluster", "groupe", "group", "betweenness", "closeness", "proximite", "eigenvector", "hits", "chemin", "path"),
            words("appearance", "appearance", "apparence", "color", "couleur", "taille", "size", "ranking", "partition", "communaute", "community", "cluster", "groupe", "group", "epaisseur", "thickness", "rafraichi"),
            words("filters", "filter", "filtr", "selection", "selectionn", "masqu", "cach", "hide", "hidden", "visible", "affich", "isole", "isolat", "ego", "centrer", "center", "cadrer", "zoom", "giant", "geante", "poids", "weight"),
            words("preview_io", "preview", "apercu", "export", "import", "png", "svg", "pdf", "gexf", "graphml", "csv", "capture", "fichier", "file", "dossier", "folder"),
            words("project", "project", "projet", "workspace", "espace de travail", "ouvrir", "open", "sauvegard", "save", "dupli", "renomm", "switch", "changer", "nouveau projet", "annul", "undo", "snapshot"),
            words("graph", "ajout", "add", "supprim", "delete", "remove", "vider", "clear", "fusion", "merge", "attribut", "attribute", "label", "position")
    );
    private static final Set<String> GRAPH_WORDS = Set.of("graph", "graphe", "network", "reseau", "node", "noeud", "edge", "arete", "workspace", "selection");
    private static final Set<String> ACTION_WORDS = Set.of("fais", "faire", "lance", "run", "applique", "execute", "calcule", "compute", "modifie", "change", "exporte", "importe", "cree", "create", "annule", "undo");

    public List<ToolDefinition> select(String prompt, ToolRegistry registry) {
        String text = fold(prompt);
        Set<String> categories = new LinkedHashSet<>();
        Set<String> names = new LinkedHashSet<>();
        for (ToolDefinition definition : registry.availableDefinitions()) {
            String readableName = definition.name().replace('_', ' ');
            if (text.contains(fold(definition.name())) || text.contains(readableName)) names.add(definition.name());
        }
        for (CategoryWords category : CATEGORIES) if (category.matches(text)) categories.add(category.category());
        boolean analysisIntent=containsFragment(text,"analy","analyse","explor","insight","diagnos","comprend","understand");
        boolean readabilityIntent=containsFragment(text,"visual","lisib","readab","beau","beaut","prett","clar","amelior","improv","prepare","polish","presentab","nettoi","clean up","tidy","organis","organiz","arrang","optimis","optimiz","mise en forme","nicer");
        if(analysisIntent)categories.add("statistics");
        if(readabilityIntent)categories.addAll(List.of("layout","statistics","appearance","filters","preview_io"));
        if(analysisIntent||readabilityIntent){categories.addAll(List.of("layout","statistics","appearance"));names.add("column_value_frequencies");}
        boolean graphRelated = containsAny(text, GRAPH_WORDS) || !categories.isEmpty() || !names.isEmpty();
        if (!graphRelated && !containsAny(text, ACTION_WORDS)) return List.of();
        if (categories.isEmpty() && containsAny(text, ACTION_WORDS)) return registry.availableDefinitions();
        names.addAll(INSPECTION_CORE);
        return registry.availableDefinitions().stream()
                .filter(definition -> names.contains(definition.name()) || categories.contains(definition.category())
                        || (categories.isEmpty() && "inspection".equals(definition.category())))
                .toList();
    }

    private static CategoryWords words(String category, String... words) { return new CategoryWords(category, List.of(words)); }
    private static boolean containsAny(String text, Set<String> words) { return words.stream().anyMatch(text::contains); }
    private static boolean containsFragment(String text,String...fragments){for(String fragment:fragments)if(text.contains(fragment))return true;return false;}
    private static String fold(String value) {
        String normalized = Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replace('_', ' ');
        return normalized.replaceAll("\\s+", " ").strip();
    }
    private record CategoryWords(String category, List<String> words) {
        boolean matches(String text) { return words.stream().map(ToolSelectionPolicy::fold).anyMatch(text::contains); }
    }
}
