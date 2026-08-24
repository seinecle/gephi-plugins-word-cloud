package org.gephi.plugins.aiassistant.tool.handlers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageInputStream;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.Node;
import org.gephi.graph.impl.GraphModelImpl;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InspectionPreviewToolsTest {
    @Test void highestDegreeReturnsEveryTieWithLabelThenIdFallback() {
        GraphModel model=new GraphModelImpl();
        Graph graph=model.getGraph();
        Node a=model.factory().newNode("a"),b=model.factory().newNode("b"),c=model.factory().newNode("c"),d=model.factory().newNode("d");
        c.setLabel("Charlie");
        graph.addNode(a);graph.addNode(b);graph.addNode(c);graph.addNode(d);
        graph.addEdge(model.factory().newEdge("ab",a,b,0,1d,false));
        graph.addEdge(model.factory().newEdge("bc",b,c,0,1d,false));
        graph.addEdge(model.factory().newEdge("cd",c,d,0,1d,false));

        ToolResult result=InspectionTools.topDegree(model,10);

        assertEquals(ToolResult.Status.SUCCESS,result.status());
        assertEquals(2,result.data().get("maximum_degree").getAsInt());
        assertEquals(2,result.data().get("total_tied").getAsInt());
        JsonArray nodes=result.data().getAsJsonArray("nodes");
        assertEquals("b",nodes.get(0).getAsJsonObject().get("display_name").getAsString());
        assertEquals("Charlie",nodes.get(1).getAsJsonObject().get("display_name").getAsString());
        assertEquals("c",nodes.get(1).getAsJsonObject().get("id").getAsString());
    }

    @Test void metricCatalogDistinguishesNativeValuesFromMaterializedStatisticColumns() {
        GraphModel model=new GraphModelImpl();Graph graph=model.getGraph();Node a=model.factory().newNode("a"),b=model.factory().newNode("b");graph.addNode(a);graph.addNode(b);graph.addEdge(model.factory().newEdge("ab",a,b,0,1d,false));
        var degree=MetricCapabilityCatalog.resolveNodeMetric(model,"degré");
        assertTrue(degree.available());
        assertEquals("graph_api",degree.metric().source());
        assertEquals(1d,degree.metric().value(a));
        var ranking=InspectionTools.rankNodes(model,degree.metric(),true,10);
        assertEquals(2,ranking.data().getAsJsonArray("nodes").size());
        assertEquals("degree",ranking.data().get("metric").getAsString());

        var unavailable=MetricCapabilityCatalog.resolveNodeMetric(model,"pagerank");
        assertTrue(unavailable.error().contains("compute_pagerank"));
        var pageRank=model.getNodeTable().addColumn("pageranks",Double.class);a.setAttribute(pageRank,.75d);b.setAttribute(pageRank,.25d);
        var materialized=MetricCapabilityCatalog.resolveNodeMetric(model,"pagerank");
        assertTrue(materialized.available());
        assertEquals("node_column",materialized.metric().source());
        JsonObject catalogue=MetricCapabilityCatalog.describe(model,java.util.List.of());
        assertTrue(catalogue.getAsJsonArray("native_node_metrics").toString().contains("degree"));
        assertTrue(catalogue.getAsJsonArray("materialized_numeric_node_columns").toString().contains("pageranks"));

        var communities=model.getNodeTable().addColumn("modularity_class",Integer.class);a.setAttribute(communities,0);b.setAttribute(communities,1);
        assertTrue(MetricCapabilityCatalog.resolveNodeMetric(model,"modularity_class").error().contains("categorical community partition"));
        JsonObject withCommunities=MetricCapabilityCatalog.describe(model,java.util.List.of());
        assertTrue(withCommunities.getAsJsonObject("community_partition").get("materialized").getAsBoolean());
        assertTrue(withCommunities.getAsJsonObject("community_partition").get("guidance").getAsString().contains("already calculated"));
        assertTrue(StatisticsTools.shouldReuseModularity(model,new JsonObject()));
        JsonObject explicitRecompute=new JsonObject();explicitRecompute.addProperty("recompute",true);
        assertTrue(!StatisticsTools.shouldReuseModularity(model,explicitRecompute));
    }

    @Test void dpiIsValidatedAndWrittenIntoPngMetadata(@TempDir Path directory)throws Exception {
        JsonObject missing=new JsonObject();
        assertThrows(IllegalArgumentException.class,()->PreviewIoTools.requiredDpi(missing));
        JsonObject invalid=new JsonObject();invalid.addProperty("dpi",12);
        assertThrows(IllegalArgumentException.class,()->PreviewIoTools.requiredDpi(invalid));
        Path png=directory.resolve("density.png");
        ImageIO.write(new BufferedImage(16,16,BufferedImage.TYPE_INT_ARGB),"png",png.toFile());

        PreviewIoTools.writePngDpi(png,300);

        try(ImageInputStream input=ImageIO.createImageInputStream(png.toFile())){
            ImageReader reader=ImageIO.getImageReaders(input).next();
            try{reader.setInput(input);IIOMetadataNode root=(IIOMetadataNode)reader.getImageMetadata(0).getAsTree("javax_imageio_png_1.0");IIOMetadataNode physical=(IIOMetadataNode)root.getElementsByTagName("pHYs").item(0);assertEquals(PreviewIoTools.pixelsPerMeter(300),Integer.parseInt(physical.getAttribute("pixelsPerUnitXAxis")));assertEquals("meter",physical.getAttribute("unitSpecifier"));}finally{reader.dispose();}
        }
        assertTrue(java.nio.file.Files.size(png)>0);
    }
}
