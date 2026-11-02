package org.gephi.plugins.aiassistant.firststeps;
import org.gephi.graph.api.*;
import org.gephi.project.api.*;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.openide.util.Lookup;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LocalActionTest {
    @Test void actualGraphApiFactsDegreeFiltersAndStaleGuards()throws Exception{
        ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);assertNotNull(pc);Project project=pc.newProject();Workspace ws=pc.getCurrentWorkspace();GraphModel m=GephiFacts.model(ws);Graph g=m.getGraph();
        Node a=m.factory().newNode("a"),b=m.factory().newNode("b"),c=m.factory().newNode("c");g.addNode(a);g.addNode(b);g.addNode(c);g.addEdge(m.factory().newEdge(a,b,true));g.addEdge(m.factory().newEdge(a,c,true));
        GephiFacts f=GephiFacts.inspect(ws);assertEquals(3,f.nodes());assertEquals(2,f.edges());assertEquals("directed",f.direction());
        GephiActions.execute("inDegree",f,new CancellationToken(),s->{},null,false);assertEquals(8,a.size());assertEquals(28,b.size());
        GephiActions.execute("outDegree",f,new CancellationToken(),s->{},null,false);assertEquals(28,a.size());assertEquals(8,b.size());
        GraphView view=m.createView(n->n==a,e->false);m.setVisibleView(view);GephiFacts visible=GephiFacts.inspect(ws);assertTrue(visible.filtered());assertEquals(3,visible.nodes());assertEquals(1,visible.visibleNodes());
        assertThrows(IllegalStateException.class,()->GephiActions.execute("degree",f,new CancellationToken(),s->{},null,false));
        m.setVisibleView(g.getView());m.destroyView(view);Workspace other=pc.newWorkspace(project);pc.openWorkspace(other);
        assertThrows(IllegalStateException.class,()->GephiActions.execute("degree",GephiFacts.inspect(ws),new CancellationToken(),s->{},null,false));assertEquals(0,GephiFacts.inspect(other).nodes());
        pc.closeCurrentProject();
    }
}
