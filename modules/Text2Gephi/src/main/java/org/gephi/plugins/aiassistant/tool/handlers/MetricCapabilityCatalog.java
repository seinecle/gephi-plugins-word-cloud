package org.gephi.plugins.aiassistant.tool.handlers;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.gephi.graph.api.Column;
import org.gephi.graph.api.DirectedGraph;
import org.gephi.graph.api.Graph;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.Node;
import org.gephi.statistics.spi.StatisticsBuilder;

/** Describes cheap Graph API metrics, materialized columns, and metrics produced by installed statistics. */
final class MetricCapabilityCatalog {
    private static final List<StatisticOutput> STATISTIC_OUTPUTS=List.of(
            output("Degree","compute_degree","degree","degree","indegree","outdegree"),
            output("WeightedDegree","compute_weighted_degree","weighted_degree","weighted degree","weighted indegree","weighted outdegree"),
            output("PageRank","compute_pagerank","pagerank","pageranks"),
            output("GraphDistance","compute_betweenness","centrality","betweenesscentrality","closnesscentrality","harmonicclosnesscentrality","eccentricity"),
            output("ConnectedComponents","compute_connected_components","components","componentnumber","strongcompnum"),
            output("ClusteringCoefficient","compute_clustering_coefficient","clustering","clustering"),
            output("Hits","compute_hits","hits","authority","hub"),
            output("EigenvectorCentrality","compute_eigenvector_centrality","eigenvector","eigencentrality"),
            output("Modularity","compute_modularity","communities","modularity_class"));
    private static final Set<String> DEGREE=aliases("degree","totaldegree","degre","degretotal");
    private static final Set<String> IN_DEGREE=aliases("indegree","degreein","degreentrant","entrant");
    private static final Set<String> OUT_DEGREE=aliases("outdegree","degreeout","degresortant","sortant");
    private static final Set<String> X=aliases("x","positionx","coordonneex");
    private static final Set<String> Y=aliases("y","positiony","coordonneey");
    private static final Set<String> Z=aliases("z","positionz","coordonneez");
    private static final Set<String> SIZE=aliases("size","nodesize","taille","tailledunoeud");

    private MetricCapabilityCatalog() { }

    static Resolution resolveNodeMetric(GraphModel model,String requested) {
        if(requested==null||requested.isBlank())return new Resolution(null,"A node metric or numeric column is required");
        Graph graph=model.getGraphVisible();String key=fold(requested);
        if("modularityclass".equals(key)||"communities".equals(key)||"community".equals(key))return unavailable("modularity_class is a categorical community partition, not a ranking metric. Use it with partition, frequency, filtering, or community-summary tools.");
        if(DEGREE.contains(key))return ok("degree","graph_api",node->graph.getDegree(node));
        if(IN_DEGREE.contains(key)){if(model.isDirected()||model.isMixed()){DirectedGraph directed=model.getDirectedGraphVisible();return ok("in_degree","graph_api",node->directed.getInDegree(node));}return unavailable("in_degree is only available for a directed or mixed graph");}
        if(OUT_DEGREE.contains(key)){if(model.isDirected()||model.isMixed()){DirectedGraph directed=model.getDirectedGraphVisible();return ok("out_degree","graph_api",node->directed.getOutDegree(node));}return unavailable("out_degree is only available for a directed or mixed graph");}
        if(X.contains(key))return ok("x","node_property",Node::x);
        if(Y.contains(key))return ok("y","node_property",Node::y);
        if(Z.contains(key))return ok("z","node_property",Node::z);
        if(SIZE.contains(key))return ok("size","node_property",Node::size);
        Column column=findNumericColumn(model,requested);
        if(column!=null)return columnMetric(column);
        for(StatisticOutput output:STATISTIC_OUTPUTS)for(String columnId:output.columns())if(fold(columnId).equals(key)||fold(output.metric()).equals(key)){Column produced=model.getNodeTable().getColumn(columnId);if(produced!=null&&produced.isNumber())return columnMetric(produced);return unavailable("Metric '"+requested+"' is not materialized. Run "+output.computeTool()+" first, then rank or style column '"+columnId+"'.");}
        return unavailable("Unknown node metric or numeric column: "+requested+". Call list_metric_capabilities for available native and computed metrics.");
    }

    static JsonObject describe(GraphModel model,Iterable<? extends StatisticsBuilder> installedBuilders) {
        JsonObject data=new JsonObject();JsonArray nativeMetrics=new JsonArray();
        nativeMetrics.add(nativeMetric("degree","graph_api",true,"Total degree, calculated on demand; no statistic or column is required."));
        nativeMetrics.add(nativeMetric("in_degree","graph_api",model.isDirected()||model.isMixed(),"Incoming degree for directed or mixed graphs."));
        nativeMetrics.add(nativeMetric("out_degree","graph_api",model.isDirected()||model.isMixed(),"Outgoing degree for directed or mixed graphs."));
        nativeMetrics.add(nativeMetric("x","node_property",true,"Current X coordinate."));nativeMetrics.add(nativeMetric("y","node_property",true,"Current Y coordinate."));nativeMetrics.add(nativeMetric("z","node_property",true,"Current Z coordinate."));nativeMetrics.add(nativeMetric("size","node_property",true,"Current node size."));
        data.add("native_node_metrics",nativeMetrics);
        JsonArray columns=new JsonArray();for(Column column:model.getNodeTable())if(column.isNumber()){JsonObject item=new JsonObject();item.addProperty("id",column.getId());item.addProperty("title",column.getTitle());item.addProperty("type",column.getTypeClass().getSimpleName());item.addProperty("origin",column.getOrigin().name());item.addProperty("dynamic",column.isDynamic());item.addProperty("read_only",column.isReadOnly());columns.add(item);}data.add("materialized_numeric_node_columns",columns);
        Column community=findColumn(model,"modularity_class");JsonObject partition=new JsonObject();partition.addProperty("column","modularity_class");partition.addProperty("materialized",community!=null);partition.addProperty("semantic_role","categorical_community_assignment");partition.addProperty("guidance",community!=null?"Communities are already calculated; reuse this column and do not recompute modularity unless explicitly requested.":"Run compute_modularity only if a community assignment is needed, then use modularity_class as a categorical partition.");data.add("community_partition",partition);
        Set<String> installed=new java.util.HashSet<>();for(StatisticsBuilder builder:installedBuilders)try{installed.add(builder.getStatistics().getClass().getSimpleName());}catch(RuntimeException ignored){}
        JsonArray computed=new JsonArray();for(StatisticOutput output:STATISTIC_OUTPUTS){JsonObject item=new JsonObject();item.addProperty("metric_family",output.metric());item.addProperty("statistic",output.statistic());item.addProperty("installed",installed.contains(output.statistic()));item.addProperty("compute_tool",output.computeTool());JsonArray produced=new JsonArray();boolean materialized=false;for(String id:output.columns()){produced.add(id);materialized|=findColumn(model,id)!=null;}item.add("columns",produced);item.addProperty("materialized",materialized);item.addProperty("availability",materialized?"ready":installed.contains(output.statistic())?"available_after_compute":"statistic_not_installed");if("communities".equals(output.metric()))item.addProperty("usage","categorical_partition_not_ranking");computed.add(item);}data.add("computed_metric_families",computed);
        JsonArray consumers=new JsonArray();for(String tool:List.of("rank_nodes_by_metric","get_top_degree_nodes","color_nodes_by_ranking","size_nodes_by_ranking","filter_by_degree"))consumers.add(tool);data.add("consumer_tools",consumers);data.addProperty("guidance","Use Graph API metrics directly. Run a statistic only when its output column is not yet materialized, then pass that column to ranking or appearance tools.");return data;
    }

    private static Column findNumericColumn(GraphModel model,String requested){Column column=model.getNodeTable().getColumn(requested);if(column==null)for(Column candidate:model.getNodeTable())if(candidate.getTitle().equalsIgnoreCase(requested)||fold(candidate.getId()).equals(fold(requested))||fold(candidate.getTitle()).equals(fold(requested))){column=candidate;break;}return column!=null&&column.isNumber()?column:null;}
    private static Column findColumn(GraphModel model,String requested){Column column=model.getNodeTable().getColumn(requested);if(column==null)for(Column candidate:model.getNodeTable())if(fold(candidate.getId()).equals(fold(requested))||fold(candidate.getTitle()).equals(fold(requested))){column=candidate;break;}return column;}
    private static JsonObject nativeMetric(String id,String source,boolean available,String description){JsonObject item=new JsonObject();item.addProperty("id",id);item.addProperty("source",source);item.addProperty("available",available);item.addProperty("materialized",false);item.addProperty("description",description);return item;}
    private static Resolution ok(String id,String source,NodeValue value){return new Resolution(new ResolvedNodeMetric(id,source,value),null);}
    private static Resolution columnMetric(Column column){return ok(column.getId(),"node_column",node->{Object value=node.getAttribute(column);return value instanceof Number number?number.doubleValue():Double.NaN;});}
    private static Resolution unavailable(String error){return new Resolution(null,error);}
    private static StatisticOutput output(String statistic,String tool,String metric,String...columns){return new StatisticOutput(statistic,tool,metric,List.of(columns));}
    private static Set<String> aliases(String...values){java.util.HashSet<String> aliases=new java.util.HashSet<>();for(String value:values)aliases.add(fold(value));return Set.copyOf(aliases);}
    private static String fold(String value){return Normalizer.normalize(value==null?"":value,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}

    record Resolution(ResolvedNodeMetric metric,String error) { boolean available(){return metric!=null;} }
    record ResolvedNodeMetric(String id,String source,NodeValue reader) { double value(Node node){return reader.value(node);} }
    @FunctionalInterface interface NodeValue { double value(Node node); }
    private record StatisticOutput(String statistic,String computeTool,String metric,List<String> columns) { }
}
