package org.gephi.plugins.aiassistant.tool.handlers;

import com.google.gson.JsonObject;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.gephi.graph.api.Graph;
import org.gephi.plugins.aiassistant.safety.UndoService;
import org.gephi.plugins.aiassistant.tool.JsonSchemas;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;
import org.gephi.project.api.ProjectController;
import org.gephi.project.api.Workspace;

public final class ProjectWorkspaceTools {
    private final UndoService undo;
    public ProjectWorkspaceTools(UndoService undo){this.undo=undo;}
    public void register(ToolRegistry r){
        r.register(t("new_project","New project","Create a new empty Gephi project. This replaces the active project.",JsonSchemas.object(),ToolRisk.PROJECT_REPLACEMENT,this::newProject));
        r.register(t("open_project","Open project","Open an existing .gephi project after closing the current project.",pathSchema(),ToolRisk.PROJECT_REPLACEMENT,this::openProject));
        JsonObject save=pathSchema();JsonSchemas.property(save,"overwrite",JsonSchemas.bool("Allow replacing an existing file"),false);r.register(t("save_project","Save project","Save the current Gephi project to an exact .gephi path.",save,ToolRisk.FILE_SYSTEM,this::saveProject));
        JsonObject name=JsonSchemas.property(JsonSchemas.object(),"name",JsonSchemas.string("Workspace name"),false);r.register(t("new_workspace","New workspace","Create and open a new workspace.",name,ToolRisk.REVERSIBLE,this::newWorkspace));
        JsonObject ws=workspaceSchema();r.register(t("duplicate_workspace","Duplicate workspace","Duplicate a workspace identified by its stable Gephi id.",ws,ToolRisk.REVERSIBLE,this::duplicate));
        JsonObject rename=workspaceSchema();JsonSchemas.property(rename,"name",JsonSchemas.string("New workspace name"),true);r.register(t("rename_workspace","Rename workspace","Rename a workspace identified by stable id.",rename,ToolRisk.REVERSIBLE,this::rename));
        r.register(t("switch_workspace","Switch workspace","Open a workspace identified by stable id.",ws,ToolRisk.READ_ONLY,this::switchWorkspace));
        r.register(t("delete_workspace","Delete workspace","Permanently delete a workspace identified by stable id.",ws,ToolRisk.DESTRUCTIVE,this::delete));
        r.register(t("create_undo_snapshot","Create undo snapshot","Manually create the rolling one-level workspace snapshot.",JsonSchemas.object(),ToolRisk.REVERSIBLE,this::snapshot));
        r.register(t("undo_last_destructive_action","Undo destructive action","Restore the rolling workspace snapshot and discard the modified workspace.",JsonSchemas.object(),ToolRisk.DESTRUCTIVE,this::restore));
    }
    private static org.gephi.plugins.aiassistant.tool.GephiTool t(String n,String title,String d,JsonObject s,ToolRisk risk,ToolFactory.Executor e){return ToolFactory.create(n,title,d,s,risk,"project",false,8000,e);}
    private static JsonObject pathSchema(){return JsonSchemas.property(JsonSchemas.object(),"path",JsonSchemas.string("Absolute file path"),true);}
    private static JsonObject workspaceSchema(){return JsonSchemas.property(JsonSchemas.object(),"workspace_id",JsonSchemas.string("Stable workspace id returned by list_workspaces"),true);}
    private ToolResult newProject(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{GephiAccess.projects().newProject();Workspace w=GephiAccess.projects().getCurrentWorkspace();JsonObject d=new JsonObject();d.addProperty("workspace_id",String.valueOf(w.getId()));return ToolResult.success(d,"Project created");});}
    private ToolResult openProject(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{Path p=PathValidator.validateImport(a.get("path").getAsString(),java.util.Set.of("gephi"));ProjectController pc=GephiAccess.projects();if(pc.hasCurrentProject())GephiAccess.onEdt(()->{pc.closeCurrentProject();return null;});pc.openProject(p.toFile());Graph g=GephiAccess.graph();JsonObject d=new JsonObject();d.addProperty("nodes",g.getNodeCount());d.addProperty("edges",g.getEdgeCount());return ToolResult.success(d,"Project opened");}
    private ToolResult saveProject(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{String raw=a.get("path").getAsString();boolean overwrite=a.has("overwrite")&&a.get("overwrite").getAsBoolean();Path p=Path.of(raw).toAbsolutePath().normalize();if(!p.getFileName().toString().toLowerCase().endsWith(".gephi"))return ToolResult.failed("Project path must end with .gephi");if(p.getParent()==null||!Files.isDirectory(p.getParent()))return ToolResult.failed("Parent directory does not exist");if(Files.exists(p)&&!overwrite)return ToolResult.failed("Refusing to overwrite existing project");return GephiAccess.onEdt(()->{ProjectController pc=GephiAccess.projects();pc.saveProject(pc.getCurrentProject(),p.toFile());JsonObject d=new JsonObject();d.addProperty("path",p.toString());return ToolResult.success(d,"Project saved");});}
    private ToolResult newWorkspace(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{ProjectController pc=GephiAccess.projects();if(!pc.hasCurrentProject())return ToolResult.failed("No project is open");Workspace w=pc.newWorkspace(pc.getCurrentProject());if(a.has("name"))pc.renameWorkspace(w,a.get("name").getAsString());pc.openWorkspace(w);JsonObject d=new JsonObject();d.addProperty("workspace_id",String.valueOf(w.getId()));return ToolResult.success(d,"Workspace created");});}
    private ToolResult duplicate(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{ProjectController pc=GephiAccess.projects();Workspace source=find(a);Workspace copy=pc.duplicateWorkspace(source);pc.openWorkspace(copy);JsonObject d=new JsonObject();d.addProperty("workspace_id",String.valueOf(copy.getId()));return ToolResult.success(d,"Workspace duplicated");});}
    private ToolResult rename(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{Workspace w=find(a);GephiAccess.projects().renameWorkspace(w,a.get("name").getAsString());return ToolResult.success(new JsonObject(),"Workspace renamed");});}
    private ToolResult switchWorkspace(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{Workspace w=find(a);GephiAccess.projects().openWorkspace(w);return ToolResult.success(new JsonObject(),"Workspace switched");});}
    private ToolResult delete(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c)throws Exception{return GephiAccess.onEdt(()->{Workspace w=find(a);GephiAccess.projects().deleteWorkspace(w);return ToolResult.success(new JsonObject(),"Workspace deleted");});}
    private ToolResult snapshot(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c){UndoService.Snapshot s=undo.snapshot("manual snapshot");return s.created()?ToolResult.success(new JsonObject(),s.message()):ToolResult.failed(s.message());}
    private ToolResult restore(JsonObject a,org.gephi.plugins.aiassistant.tool.ToolContext c){return undo.restore();}
    private static Workspace find(JsonObject a){String id=a.get("workspace_id").getAsString();ProjectController pc=GephiAccess.projects();if(!pc.hasCurrentProject())throw new IllegalStateException("No project is open");return pc.getCurrentProject().getWorkspaces().stream().filter(w->String.valueOf(w.getId()).equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Workspace not found: "+id));}
}
