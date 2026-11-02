package org.gephi.plugins.aiassistant.firststeps;

import org.gephi.graph.api.*;
import org.gephi.project.api.*;
import org.openide.util.Lookup;

public record GephiFacts(Workspace workspace,int nodes,int edges,int visibleNodes,int visibleEdges,String direction,boolean filtered,int version,GraphView view,boolean communities) {
    public static Workspace current(){ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);return pc==null?null:pc.getCurrentWorkspace();}
    public static GraphModel model(Workspace workspace){return Lookup.getDefault().lookup(GraphController.class).getGraphModel(workspace);}
    public static GephiFacts inspect(Workspace workspace){
        if(workspace==null)return new GephiFacts(null,0,0,0,0,"none",false,0,null,false);
        GraphModel m=model(workspace);Graph g=m.getGraph();g.readLock();try{
            Graph v=m.getGraphVisible();return new GephiFacts(workspace,g.getNodeCount(),g.getEdgeCount(),v.getNodeCount(),v.getEdgeCount(),g.isMixed()?"mixed":g.isDirected()?"directed":"undirected",!v.getView().isMainView(),g.getVersion(),v.getView(),m.getNodeTable().getColumn("modularity_class")!=null);
        }finally{g.readUnlock();}
    }
    public boolean matchesCurrent(){return workspace==current();}
    public String key(){return workspace==null?"no-workspace":workspace.getProject().getUniqueIdentifier()+":"+workspace.getId();}
    public boolean usable(){return nodes>0&&visibleNodes>0;}
}
