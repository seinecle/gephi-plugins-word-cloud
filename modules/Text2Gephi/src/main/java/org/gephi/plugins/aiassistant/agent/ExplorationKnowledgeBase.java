package org.gephi.plugins.aiassistant.agent;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Selects concise expert guidance from the bundled, versioned exploration knowledge. */
final class ExplorationKnowledgeBase {
    static final String VERSION = "1.0";
    private static final String RESOURCE = "/org/gephi/plugins/aiassistant/agent/exploration-knowledge-v1.txt";
    private static final int MAX_GUIDANCE_CHARACTERS = 7000;
    private final Map<String, String> sections;

    ExplorationKnowledgeBase() {
        sections = load();
    }

    String guidance(String userPrompt) {
        String prompt = fold(userPrompt);
        Set<String> selected = new LinkedHashSet<>();
        boolean analysis = contains(prompt, "analy", "analyse", "explor", "insight", "comprend", "understand", "diagnos");
        boolean readability = contains(prompt, "visual", "lisib", "readab", "beau", "beaut", "prett", "clar", "amelior", "improv", "prepare", "polish", "presentab", "nettoi", "clean up", "tidy", "organis", "organiz", "arrang", "optimis", "optimiz", "mise en forme", "nicer");
        boolean broad = analysis || readability;
        if (broad) selected.add("core");
        if (broad) selected.add("baseline_workflow");
        if (analysis) selected.add("analysis");
        if (readability) selected.add("readability");
        if (broad || contains(prompt, "communaute", "community", "communities", "cluster", "groupe", "group", "partition", "modular")) selected.add("communities");
        if (contains(prompt, "filter", "filtr", "masqu", "cach", "hide", "visible", "giant", "geante", "isole", "isolat")) selected.add("filters");
        if (contains(prompt, "semantic", "semantique", "text", "terme", "term", "word", "mot", "cooccurr", "co-occurr")) selected.add("semantic");
        if (contains(prompt, "bipart", "bi-part", "multipart", "multi-part", "k-part", "projection")) selected.add("multipartite");
        if (contains(prompt, "dynamic", "dynamique", "timeline", "temporel", "temporal", "time slice")) selected.add("dynamic");
        if (contains(prompt, "import", "export", "csv", "spreadsheet", "tableur", "png", "pdf", "svg", "gexf", "graphml")) selected.add("import_export");
        if (selected.isEmpty()) return "";
        selected.add("provenance");
        StringBuilder result = new StringBuilder("LOCAL EXPLORATION KNOWLEDGE v").append(VERSION)
                .append(" (apply selectively; it is guidance, not a mandatory recipe):\n");
        for (String name : selected) {
            String section = sections.get(name);
            if (section != null) result.append("\n[").append(name).append("]\n").append(section).append('\n');
        }
        if (result.length() <= MAX_GUIDANCE_CHARACTERS) return result.toString().strip();
        return result.substring(0, MAX_GUIDANCE_CHARACTERS) + "\n[guidance truncated]";
    }

    private static Map<String, String> load() {
        try (InputStream input = ExplorationKnowledgeBase.class.getResourceAsStream(RESOURCE)) {
            if (input == null) throw new IllegalStateException("Exploration knowledge resource is missing");
            String source = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            Map<String, StringBuilder> builders = new LinkedHashMap<>();
            String current = null;
            for (String line : source.split("\\R")) {
                if (line.startsWith("@@")) {
                    current = line.substring(2).strip();
                    if (current.isEmpty() || builders.putIfAbsent(current, new StringBuilder()) != null) {
                        throw new IllegalStateException("Invalid or duplicate exploration knowledge section: " + current);
                    }
                } else if (current != null) {
                    builders.get(current).append(line).append('\n');
                }
            }
            Map<String, String> loaded = new LinkedHashMap<>();
            builders.forEach((name, value) -> loaded.put(name, value.toString().strip()));
            for (String required : Set.of("core", "baseline_workflow", "analysis", "communities", "readability", "provenance")) {
                if (!loaded.containsKey(required) || loaded.get(required).isBlank()) throw new IllegalStateException("Missing exploration knowledge section: " + required);
            }
            return Map.copyOf(loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot load exploration knowledge", exception);
        }
    }

    private static boolean contains(String value, String... fragments) {
        for (String fragment : fragments) if (value.contains(fragment)) return true;
        return false;
    }

    private static String fold(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }
}
