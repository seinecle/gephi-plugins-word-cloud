package org.gephi.plugins.aiassistant.firststeps;

import com.google.gson.*;
import java.awt.Color;
import java.io.*;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import org.gephi.graph.api.*;
import org.gephi.layout.spi.*;
import org.gephi.statistics.spi.*;
import org.gephi.utils.longtask.spi.LongTask;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.project.api.*;
import org.gephi.io.exporter.api.ExportController;
import org.gephi.io.exporter.spi.Exporter;
import org.gephi.preview.api.*;
import org.gephi.visualization.api.VisualizationController;
import org.openide.util.Lookup;

/** Explicit local bindings. Never dispatches arbitrary tool names or arguments from text. */
public final class GephiActions {
    /** Only detail can be checkpointed. The local observation can include a name from this workspace. */
    public record Result(Workspace workspace, String detail, GephiFacts facts, String observation) {
        Result(Workspace workspace, String detail, GephiFacts facts) {
            this(workspace, detail, facts, "");
        }
    }
    private static final Color[] COLORS={new Color(38,114,143),new Color(222,133,66),new Color(119,151,62),new Color(170,89,117),new Color(113,106,170),new Color(138,112,82),new Color(84,152,148),new Color(145,145,145)};
    private GephiActions(){}
    private static void valid(GephiFacts facts, CancellationToken token) {
        token.throwIfCancelled();
        if (!facts.matchesCurrent()) throw new IllegalStateException("WORKSPACE_CHANGED");
        if (!facts.unchanged()) throw new IllegalStateException("GRAPH_CHANGED");
    }

    private static <T>T edt(Callable<T> task)throws Exception{
        if(SwingUtilities.isEventDispatchThread())return task.call();
        FutureTask<T> f=new FutureTask<>(task);SwingUtilities.invokeLater(f);return f.get(15,TimeUnit.SECONDS);
    }
    public static Result createWorkspace(String name,CancellationToken token)throws Exception{
        ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);
        // Separate native project initialization, workspace creation and selection event turns.
        // Host workspace tabs must process initialize/rename before our explicit selection.
        Project project=edt(()->{token.throwIfCancelled();return pc.hasCurrentProject()?pc.getCurrentProject():pc.newProject();});
        Workspace w=edt(()->{token.throwIfCancelled();if(pc.getCurrentProject()!=project)throw new IllegalStateException("WORKSPACE_CHANGED");Workspace created=pc.newWorkspace(project);pc.renameWorkspace(created,name);return created;});
        edt(()->{token.throwIfCancelled();if(pc.getCurrentProject()!=project)throw new IllegalStateException("WORKSPACE_CHANGED");pc.openWorkspace(w);return null;});
        return new Result(w,"NEW_WORKSPACE",GephiFacts.inspect(w));
    }
    public static Result example(CancellationToken token)throws Exception{
        token.throwIfCancelled();Result created=createWorkspace(I18n.text("ui.workspace.example"),token);Workspace w=created.workspace();
        GraphModel m=GephiFacts.model(w);Graph g=m.getGraph();
        JsonObject fixture;try(var in=GephiActions.class.getResourceAsStream("/firststeps/lesmis.json")){fixture=JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();}
        if(w!=GephiFacts.current())throw new IllegalStateException("WORKSPACE_CHANGED");
        g.writeLock();try{
            int i=0;for(JsonElement n:fixture.getAsJsonArray("nodes")){token.throwIfCancelled();Node node=m.factory().newNode(n.getAsString());node.setLabel(n.getAsString());double angle=2*Math.PI*i++/77;node.setX((float)(200*Math.cos(angle)));node.setY((float)(200*Math.sin(angle)));node.setSize(10);g.addNode(node);}
            for(JsonElement e:fixture.getAsJsonArray("edges")){token.throwIfCancelled();JsonObject v=e.getAsJsonObject();g.addEdge(m.factory().newEdge(g.getNode(v.get("source").getAsString()),g.getNode(v.get("target").getAsString()),0,v.get("weight").getAsDouble(),false));}
        }finally{g.writeUnlock();}
        token.throwIfCancelled();if(w!=GephiFacts.current())throw new IllegalStateException("WORKSPACE_CHANGED");
        if(g.getNodeCount()!=77||g.getEdgeCount()!=254||!g.isUndirected())throw new IllegalStateException("EXAMPLE_POSTCONDITION_FAILED");return new Result(w,"77 / 254",GephiFacts.inspect(w));
    }
    public static Result execute(String action,GephiFacts facts,CancellationToken token,Consumer<String> progress,Path destination,boolean overwrite)throws Exception{
        valid(facts, token);
        String reason = GuideChoices.blocked(action, facts);
        if (reason != null) throw new IllegalStateException(reason);
        GraphModel m=GephiFacts.model(facts.workspace());Graph g=m.getGraphVisible();
        String observation = "";
        String detail;
        switch(action){
            case "layout"->detail=layout(m,g,facts,token,progress);
            case "degree", "inDegree", "outDegree" -> {
                LinkCounts counts = degree(m, g, action, facts, token);
                detail = action + " / " + counts.min() + "–" + counts.max();
                observation = counts.observation(action);
            }
            case "communities","reuseCommunities"->detail=communities(m,g,action,facts,token,progress);
            case "spacing"->{g.writeLock();try{valid(facts,token);for(Node n:g.getNodes().toArray()){float x=n.x()*1.15f,y=n.y()*1.15f;if(!Float.isFinite(x)||!Float.isFinite(y))throw new IllegalStateException("NONFINITE_COORDINATE");n.setX(x);n.setY(y);}}finally{g.writeUnlock();}detail="1.15";}
            case "labels"->{
                edt(()->{valid(facts,token);VisualizationController vc=Lookup.getDefault().lookup(VisualizationController.class);if(vc==null)throw new IllegalStateException("LABELS_UNAVAILABLE");vc.setShowNodeLabels(true);if(!vc.getModel().isShowNodeLabels())throw new IllegalStateException("LABEL_POSTCONDITION_FAILED");return null;});
                PreviewController pc=Lookup.getDefault().lookup(PreviewController.class);PreviewModel pm=pc.getModel(facts.workspace());pm.getProperties().putValue(PreviewProperty.SHOW_NODE_LABELS,true);detail="LABELS_SHOWN";
            }
            case "exportSvg","exportPng"->detail=export(action,facts,token,destination,overwrite);
            default->throw new IllegalArgumentException("ACTION_NOT_ALLOWED");
        }
        valid(facts,token);
        if(action.equals("layout"))edt(()->{valid(facts,token);VisualizationController vc=Lookup.getDefault().lookup(VisualizationController.class);if(vc!=null)vc.centerOnGraph();return null;});
        return new Result(facts.workspace(), detail, GephiFacts.inspect(facts.workspace()), observation);
    }
    private static String layout(GraphModel model,Graph g,GephiFacts facts,CancellationToken token,Consumer<String> progress)throws Exception{
        if(g.getNodeCount()==1||g.getEdgeCount()==0){g.writeLock();try{valid(facts,token);int i=0,n=g.getNodeCount();for(Node node:g.getNodes().toArray()){double angle=2*Math.PI*i++/n;node.setX(n==1?0:(float)(200*Math.cos(angle)));node.setY(n==1?0:(float)(200*Math.sin(angle)));}}finally{g.writeUnlock();}return "CIRCLE";}
        Layout layout=null;for(LayoutBuilder b:Lookup.getDefault().lookupAll(LayoutBuilder.class))if(b.getClass().getName().toLowerCase(Locale.ROOT).contains("forceatlas2")){layout=b.buildLayout();break;}
        if(layout==null)throw new IllegalStateException("FORCEATLAS2_UNAVAILABLE");layout.setGraphModel(model);layout.resetPropertiesValues();
        // Public setters in Gephi 0.11.1; optional curated bounded settings, never arbitrary client parameters.
        setter(layout,"setThreadsCount",2);setter(layout,"setAdjustSizes",true);setter(layout,"setBarnesHutOptimize",g.getNodeCount()>1000);setter(layout,"setScalingRatio",g.getNodeCount()>1000?10.0:2.0);
        long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(10);int iterations=0;
        try{layout.initAlgo();while(iterations<500&&System.nanoTime()<end&&layout.canAlgo()){
            valid(facts,token);layout.goAlgo();iterations++;if(iterations%20==0)progress.accept(Integer.toString(iterations));
        }}finally{layout.endAlgo();}
        valid(facts,token);g.readLock();try{for(Node n:g.getNodes().toArray())if(!Float.isFinite(n.x())||!Float.isFinite(n.y()))throw new IllegalStateException("LAYOUT_POSTCONDITION_FAILED");}finally{g.readUnlock();}
        return "ForceAtlas2 / "+iterations;
    }
    private static void setter(Object object,String name,Object value)throws Exception{
        for(Method method:object.getClass().getMethods())if(method.getName().equals(name)&&method.getParameterCount()==1){method.invoke(object,value);return;}
        throw new IllegalStateException("SETTING_UNAVAILABLE");
    }
    /** Count the visible links once, using the same measurements for the drawing and its explanation. */
    private static LinkCounts degree(GraphModel model, Graph graph, String action, GephiFacts facts, CancellationToken token) {
        graph.writeLock();
        try {
            valid(facts, token);
            Node[] nodes = graph.getNodes().toArray();
            int[] values = new int[nodes.length];
            int min = Integer.MAX_VALUE;
            int max = -1;
            int largest = 0;
            int ties = 0;
            for (int i = 0; i < nodes.length; i++) {
                token.throwIfCancelled();
                int count = switch (action) {
                    case "inDegree" -> model.getDirectedGraphVisible().getInDegree(nodes[i]);
                    case "outDegree" -> model.getDirectedGraphVisible().getOutDegree(nodes[i]);
                    default -> graph.getDegree(nodes[i]);
                };
                values[i] = count;
                min = Math.min(min, count);
                if (count > max) {
                    max = count;
                    largest = i;
                    ties = 1;
                } else if (count == max) {
                    ties++;
                }
            }
            for (int i = 0; i < nodes.length; i++) {
                token.throwIfCancelled();
                float size = max == min ? 18 : 8 + 20f * (values[i] - min) / (max - min);
                nodes[i].setSize(size);
                if (!Float.isFinite(nodes[i].size()) || Math.abs(nodes[i].size() - size) > .001) {
                    throw new IllegalStateException("SIZE_POSTCONDITION_FAILED");
                }
            }
            return new LinkCounts(min, max, ties, ties == 1 ? displayName(nodes[largest]) : "");
        } finally {
            graph.writeUnlock();
        }
    }

    private static String displayName(Node node) {
        String name = node.getLabel();
        if ((name == null || name.isBlank()) && node.getId() instanceof String id) name = id;
        // Never truncate two possible names into one. Keep the result short and on one line.
        if (name == null || name.isBlank() || name.length() > 48 || name.codePoints().anyMatch(c ->
                Character.isISOControl(c) || Character.getType(c) == Character.FORMAT
                || c == 0x2028 || c == 0x2029)) return "";
        return name;
    }

    private record LinkCounts(int min, int max, int ties, String name) {
        String observation(String action) {
            String metric = I18n.text("ui.count." + action);
            if (min == max) return I18n.text("ui.count.equal", metric, max);
            if (ties > 1) return I18n.text("ui.count.tie", metric, max, ties);
            if (name.isBlank()) return I18n.text("ui.count.maximum", metric, max);
            return I18n.text("ui.count.largest", metric, max, name);
        }
    }

    private static String communities(GraphModel m,Graph g,String action,GephiFacts facts,CancellationToken token,Consumer<String> progress)throws Exception{
        if(m.isMixed()||g.getEdgeCount()==0)throw new IllegalStateException("COMMUNITIES_REQUIRE_NONMIXED_EDGES");
        double totalWeight=0;g.readLock();try{for(Edge e:g.getEdges().toArray()){double weight=e.getWeight();if(!Double.isFinite(weight)||weight<0)throw new IllegalStateException("UNSUPPORTED_COMMUNITY_WEIGHTS");totalWeight+=weight;}}finally{g.readUnlock();}
        if(!(totalWeight>0)||!Double.isFinite(totalWeight))throw new IllegalStateException("UNSUPPORTED_COMMUNITY_WEIGHTS");
        if(!action.equals("reuseCommunities")){
            Statistics stat=null;for(StatisticsBuilder b:Lookup.getDefault().lookupAll(StatisticsBuilder.class)){Statistics candidate=b.getStatistics();if(candidate.getClass().getSimpleName().equals("Modularity")){stat=candidate;break;}}
            if(!(stat instanceof LongTask task))throw new IllegalStateException("CANCELLABLE_MODULARITY_UNAVAILABLE");
            setter(stat,"setRandom",false);setter(stat,"setUseWeight",true);setter(stat,"setResolution",1.0);
            token.onCancel(task::cancel);ScheduledExecutorService timeout=Executors.newSingleThreadScheduledExecutor();
            Future<?> timer=timeout.schedule(()->{token.cancel();task.cancel();},15,TimeUnit.SECONDS);
            try{progress.accept("MODULARITY");stat.execute(m);valid(facts,token);}finally{timer.cancel(false);timeout.shutdownNow();}
        }
        Column column=m.getNodeTable().getColumn("modularity_class");if(column==null)throw new IllegalStateException("NO_COMMUNITY_ASSIGNMENTS");
        Map<Object, Color> colors = new LinkedHashMap<>();
        g.writeLock();
        try {
            valid(facts, token);
            Node[] nodes = g.getNodes().toArray();
            Color[] palette = new Color[nodes.length];
            for (int i = 0; i < nodes.length; i++) {
                token.throwIfCancelled();
                Object value = nodes[i].getAttribute(column);
                if (value == null) throw new IllegalStateException("MISSING_COMMUNITY_ASSIGNMENT");
                palette[i] = colors.computeIfAbsent(value, key -> COLORS[colors.size() % COLORS.length]);
            }
            for (int i = 0; i < nodes.length; i++) {
                token.throwIfCancelled();
                nodes[i].setColor(palette[i]);
            }
        } finally {
            g.writeUnlock();
        }
        return colors.size()+" / "+(action.equals("reuseCommunities")?"FRESHNESS_UNKNOWN":"COMPUTED_VISIBLE");
    }
    private static String export(String action,GephiFacts facts,CancellationToken token,Path destination,boolean overwrite)throws Exception{
        if(destination==null)throw new CancellationException();String format=action.equals("exportSvg")?"svg":"png";
        Path path=destination.toAbsolutePath().normalize();if(Files.isSymbolicLink(path)||(!overwrite&&Files.exists(path)))throw new IllegalStateException("OVERWRITE_NOT_APPROVED");
        ExportController ec=Lookup.getDefault().lookup(ExportController.class);Exporter exporter=ec.getExporter(format);if(exporter==null)throw new IllegalStateException("EXPORTER_UNAVAILABLE");exporter.setWorkspace(facts.workspace());
        PreviewController pc=Lookup.getDefault().lookup(PreviewController.class);pc.refreshPreview(facts.workspace());
        if(exporter instanceof LongTask task)token.onCancel(task::cancel);
        if(format.equals("png")){setter(exporter,"setWidth",1600);setter(exporter,"setHeight",1200);}
        Path tmp=Files.createTempFile(path.getParent(),".firststeps-export-","."+format);
        try{
            valid(facts,token);ec.exportFile(tmp.toFile(),exporter);valid(facts,token);
            if(Files.size(tmp)==0)throw new IllegalStateException("EMPTY_EXPORT");
            if(format.equals("png")){if(ImageIO.read(tmp.toFile())==null)throw new IllegalStateException("INVALID_PNG");org.gephi.plugins.aiassistant.tool.handlers.PreviewIoTools.writePngDpi(tmp,150);}
            else{javax.xml.parsers.DocumentBuilderFactory f=javax.xml.parsers.DocumentBuilderFactory.newInstance();f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setNamespaceAware(true);var doc=f.newDocumentBuilder().parse(tmp.toFile());if(!"svg".equals(doc.getDocumentElement().getLocalName()))throw new IllegalStateException("INVALID_SVG");}
            valid(facts,token);if(overwrite)Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);else Files.move(tmp,path);
            if(!Files.isRegularFile(path)||Files.size(path)==0)throw new IllegalStateException("EXPORT_POSTCONDITION_FAILED");return path.toString();
        }finally{Files.deleteIfExists(tmp);}
    }
}
