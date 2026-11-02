package org.gephi.firststeps;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Trusted, versioned data; never contains scripts or provider configuration. */
public final class Workflow {
    public static final List<String> LANGUAGES=List.of("en","fr","zh","it","de");
    public static String language(Locale locale){return LANGUAGES.contains(locale.getLanguage())?locale.getLanguage():"en";}
    public static final Set<String> ACTIONS = Set.of("inspect", "import", "example", "newWorkspace", "layout", "degree", "inDegree", "outDegree", "communities", "reuseCommunities", "labels", "spacing", "exportSvg", "exportPng", "resource:cowo", "resource:gaze", "resource:similarity", "resource:vosviewer");
    public record Copy(String title, String text, String why) {}
    public record Choice(String id, Map<String,String> label, String intent, String target, String action) {
        public String label(String locale) { return label.getOrDefault(locale,label.get("en")); }
    }
    public record Step(String id, Map<String,Copy> content, String prerequisite, List<Choice> choices,
                       String success, String failure, String cancellation, String recovery, String postcondition,
                       String provenance, boolean terminal, String automatic) {
        public Copy copy(String locale) { return content.getOrDefault(locale,content.get("en")); }
    }
    public record Definition(String version, String start, List<Step> steps) {}
    private final Definition definition;
    private final Map<String,Step> byId = new LinkedHashMap<>();
    public Workflow(Definition definition) {
        this.definition = definition;
        if (definition == null || definition.version == null || definition.steps == null) throw new IllegalArgumentException("Missing workflow");
        for (Step step : definition.steps) {
            if (step.id == null || byId.putIfAbsent(step.id, step) != null) throw new IllegalArgumentException("Duplicate/missing step");
        }
        validate();
    }
    public static Workflow load() {
        return load((key,locale)->ResourceBundle.getBundle("org.gephi.firststeps.Bundle",Locale.forLanguageTag(locale),Workflow.class.getClassLoader(),ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)).getString(key));
    }
    public static Workflow load(java.util.function.BiFunction<String,String,String> strings) {
        try (InputStream in = Workflow.class.getResourceAsStream("/firststeps/workflow.json")) {
            if (in == null) throw new IllegalStateException("Workflow resource missing");
            Definition definition=new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Definition.class);
            new Workflow(definition); // validate trusted structure and legacy EN/FR reference before hydration
            List<Step> localized=new ArrayList<>();
            for(Step s:definition.steps){
                Map<String,Copy> content=new LinkedHashMap<>();List<Choice> choices=new ArrayList<>();
                for(String locale:LANGUAGES)content.put(locale,new Copy(strings.apply("step."+s.id+".title",locale),strings.apply("step."+s.id+".text",locale),strings.apply("step."+s.id+".why",locale)));
                for(Choice c:s.choices){Map<String,String> labels=new LinkedHashMap<>();for(String locale:LANGUAGES)labels.put(locale,strings.apply("choice."+s.id+"."+c.id,locale));choices.add(new Choice(c.id,Collections.unmodifiableMap(labels),c.intent,c.target,c.action));}
                localized.add(new Step(s.id,Collections.unmodifiableMap(content),s.prerequisite,List.copyOf(choices),s.success,s.failure,s.cancellation,s.recovery,s.postcondition,s.provenance,s.terminal,s.automatic));
            }
            return new Workflow(new Definition(definition.version,definition.start,List.copyOf(localized)));
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    public String version() { return definition.version; }
    public String start() { return definition.start; }
    public Collection<Step> steps() { return Collections.unmodifiableCollection(byId.values()); }
    public Step step(String id) { Step s = byId.get(id); if (s == null) throw new IllegalArgumentException("Unknown step"); return s; }
    public Choice choice(String step, String choice) { return step(step).choices.stream().filter(c -> c.id.equals(choice)).findFirst().orElseThrow(() -> new IllegalArgumentException("Choice not allowed")); }
    public Set<String> intents(String id) {
        Set<String> result = new LinkedHashSet<>(); step(id).choices.forEach(c -> result.add(c.id));
        result.addAll(List.of("HELP", "START", "BACK", "NONE", "AMBIGUOUS", "OUT_OF_SCOPE")); return result;
    }
    private List<String> targets(Step s) {
        List<String> t = new ArrayList<>(); s.choices.forEach(c -> t.add(c.target));
        for (String x : new String[]{s.success,s.failure,s.cancellation,s.recovery,s.automatic}) if (x != null) t.add(x);
        return t;
    }
    private void validate() {
        step(definition.start);
        for (Step s : steps()) {
            if (!Set.of("none","graph","edges").contains(s.prerequisite)) throw new IllegalArgumentException("Unknown prerequisite: " + s.id);
            if (s.content == null || s.choices == null) throw new IllegalArgumentException("Missing content");
            for (String locale : List.of("en","fr")) {
                Copy c = s.content.get(locale); if (c == null || c.title == null || c.text == null || c.why == null) throw new IllegalArgumentException("Missing localization: " + s.id);
            }
            Set<String> ids = new HashSet<>(); boolean action = false;
            for (Choice c : s.choices) {
                if (c.id == null || !ids.add(c.id) || c.intent == null) throw new IllegalArgumentException("Duplicate/missing choice");
                for (String locale : List.of("en","fr")) if (c.label == null || c.label.get(locale) == null) throw new IllegalArgumentException("Missing choice localization");
                if (c.action != null) { action = true; if (!ACTIONS.contains(c.action)) throw new IllegalArgumentException("Unknown action"); }
            }
            if (action && (s.success == null || s.failure == null || s.cancellation == null || s.recovery == null || s.postcondition == null)) throw new IllegalArgumentException("Missing action paths: " + s.id);
            if (s.choices.isEmpty() && s.automatic == null && !s.terminal) throw new IllegalArgumentException("Dead end");
            targets(s).forEach(this::step);
            Set<String> auto = new HashSet<>(); Step at = s;
            while (at.automatic != null) { if (!auto.add(at.id)) throw new IllegalArgumentException("Automatic cycle"); at = step(at.automatic); }
        }
        Set<String> seen = new HashSet<>(); Deque<String> todo = new ArrayDeque<>(); todo.add(start());
        while (!todo.isEmpty()) { String id=todo.remove(); if (seen.add(id)) todo.addAll(targets(step(id))); }
        if (seen.size() != byId.size()) throw new IllegalArgumentException("Unreachable steps: " + byId.keySet().stream().filter(id -> !seen.contains(id)).toList());
    }
    public String mermaid() {
        StringBuilder out=new StringBuilder("flowchart TD\n");
        for (Step s:steps()) for (Choice c:s.choices) out.append("  ").append(s.id).append(" -->|\"").append(c.id).append(c.action == null ? "" : " / " + c.action).append("\"| ").append(c.target).append("\n");
        return out.toString();
    }
}
