package org.gephi.plugins.aiassistant.safety;

import com.google.gson.JsonObject;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphController;
import org.gephi.project.api.Project;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.openide.util.Lookup;

public final class WorkspaceUndoService implements UndoService {
    private final long maximumElements; private final ProjectController suppliedProjects;private final GraphController suppliedGraphs;private Workspace snapshot; private Project snapshotProject; private String originalName;
    public WorkspaceUndoService(long maximumElements) { this(maximumElements,null,null); }
    public WorkspaceUndoService(long maximumElements,ProjectController projects,GraphController graphs) { this.maximumElements = maximumElements;this.suppliedProjects=projects;this.suppliedGraphs=graphs; }
    @Override public synchronized Snapshot snapshot(String action) {
        ProjectController pc=projects();GraphController gc=graphs();if(pc==null||gc==null||pc.getCurrentWorkspace()==null)return new Snapshot(false,"No workspace is open");
        Workspace original=pc.getCurrentWorkspace();Graph graph=gc.getGraphModel(original).getGraph();long elements=(long)graph.getNodeCount()+graph.getEdgeCount();if(elements>maximumElements)return new Snapshot(false,"Graph has "+elements+" elements; automatic snapshot limit is "+maximumElements);
        try{discardOld(pc);originalName=original.getName();snapshot=pc.duplicateWorkspace(original);snapshotProject=pc.getCurrentProject();pc.renameWorkspace(snapshot,"[undo] "+action);pc.openWorkspace(original);return new Snapshot(true,"Undo snapshot created");}catch(Exception e){snapshot=null;snapshotProject=null;return new Snapshot(false,"Snapshot failed: "+e.getMessage());}
    }
    @Override public synchronized ToolResult restore() {
        ProjectController pc=projects();GraphController gc=graphs();if(pc==null||gc==null||snapshot==null||snapshotProject!=pc.getCurrentProject())return ToolResult.failed("No undo snapshot is available for the current project");
        try{Workspace modified=pc.getCurrentWorkspace();Workspace restored=pc.duplicateWorkspace(snapshot);pc.renameWorkspace(restored,originalName==null?"Restored workspace":originalName);pc.openWorkspace(restored);if(modified!=null&&modified!=snapshot&&modified!=restored)pc.deleteWorkspace(modified);pc.deleteWorkspace(snapshot);snapshot=null;snapshotProject=null;Graph g=gc.getGraphModel(restored).getGraph();JsonObject d=new JsonObject();d.addProperty("workspace_id",String.valueOf(restored.getId()));d.addProperty("nodes",g.getNodeCount());d.addProperty("edges",g.getEdgeCount());return ToolResult.success(d,"Last destructive action undone");}catch(Exception e){return ToolResult.failed("Undo failed: "+e.getMessage());}
    }
    @Override public synchronized boolean available(){return snapshot!=null;}
    private void discardOld(ProjectController pc){if(snapshot!=null&&snapshotProject==pc.getCurrentProject()){try{pc.deleteWorkspace(snapshot);}catch(Exception ignored){}}snapshot=null;snapshotProject=null;}
    private ProjectController projects(){return suppliedProjects==null?Lookup.getDefault().lookup(ProjectController.class):suppliedProjects;}
    private GraphController graphs(){return suppliedGraphs==null?Lookup.getDefault().lookup(GraphController.class):suppliedGraphs;}
}
