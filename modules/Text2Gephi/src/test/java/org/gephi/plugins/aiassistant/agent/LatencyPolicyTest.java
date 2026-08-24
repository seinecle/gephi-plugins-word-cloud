package org.gephi.plugins.aiassistant.agent;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.gephi.plugins.aiassistant.provider.ChatMessage;
import org.gephi.plugins.aiassistant.safety.OutputLimiter;
import org.gephi.plugins.aiassistant.tool.GephiTool;
import org.gephi.plugins.aiassistant.tool.JsonSchemas;
import org.gephi.plugins.aiassistant.tool.ToolContext;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;
import org.junit.jupiter.api.Test;

class LatencyPolicyTest {
    @Test void simpleConversationSendsNoTools() {
        ToolRegistry registry=registry();
        assertTrue(new ToolSelectionPolicy().select("Tu m'entends ?",registry).isEmpty());
    }

    @Test void combinedRequestOnlySendsRelevantCategoriesAndInspectionCore() {
        List<ToolDefinition> selected=new ToolSelectionPolicy().select("Calcule la modularité et colore les communautés.",registry());
        List<String> names=selected.stream().map(ToolDefinition::name).toList();
        assertTrue(names.containsAll(List.of("get_graph_summary","compute_modularity","color_nodes")));
        assertFalse(names.contains("save_project"));
        assertFalse(names.contains("add_node"));
    }

    @Test void unknownActionFallsBackToCompleteCatalogue() {
        ToolRegistry registry=registry();
        assertEquals(registry.availableDefinitions().size(),new ToolSelectionPolicy().select("Fais ce qui est nécessaire.",registry).size());
    }

    @Test void frenchHideByDegreeRequestIncludesDegreeFilter() {
        List<String> names=new ToolSelectionPolicy().select("Cache les nœuds du graphe avec un degré inférieur à 2.",registry()).stream().map(ToolDefinition::name).toList();
        assertTrue(names.contains("filter_by_degree"));
    }

    @Test void highestDegreeQuestionIncludesDirectRankingTool() {
        List<String> names=new ToolSelectionPolicy().select("Quel nœud a le degree le plus élevé ?",registry()).stream().map(ToolDefinition::name).toList();
        assertTrue(names.contains("get_top_degree_nodes"));
        assertTrue(names.contains("rank_nodes_by_metric"));
        assertTrue(names.contains("list_metric_capabilities"));
    }

    @Test void expansionWithoutTheWordLayoutStillSelectsLayoutTools() {
        List<String> names=new ToolSelectionPolicy().select("Expand x2",registry()).stream().map(ToolDefinition::name).toList();
        assertTrue(names.contains("run_layout"));
        assertTrue(names.contains("get_layout_properties"));
    }

    @Test void broadExplorationRequestsReceiveToolsNeededForAnAutonomousWorkflow() {
        List<String> analysis=new ToolSelectionPolicy().select("Analyse ce graphe",registry()).stream().map(ToolDefinition::name).toList();
        assertTrue(analysis.contains("compute_modularity"));
        assertTrue(analysis.contains("run_layout"));
        assertTrue(analysis.contains("color_nodes"));
        assertTrue(analysis.contains("column_value_frequencies"));
        assertTrue(analysis.contains("get_top_degree_nodes"));
        List<String> readability=new ToolSelectionPolicy().select("Rends ce graphe lisible et beau",registry()).stream().map(ToolDefinition::name).toList();
        assertTrue(readability.contains("run_layout"));
        assertTrue(readability.contains("color_nodes"));
        assertTrue(readability.contains("filter_by_degree"));
        assertTrue(readability.contains("compute_modularity"));
        assertTrue(readability.contains("column_value_frequencies"));
        assertTrue(readability.contains("get_top_degree_nodes"));
    }

    @Test void conversationWindowIsBoundedAndSummarizesOlderTurns() {
        Conversation conversation=new Conversation();
        for(int i=0;i<30;i++)conversation.add(ChatMessage.user("message "+i+" "+"x".repeat(100)));
        List<ChatMessage> window=conversation.boundedMessages(6,900);
        assertTrue(window.size()<=7);
        assertTrue(window.get(0).content().startsWith("Earlier conversation summary"));
        assertTrue(window.stream().mapToInt(m->m.content().length()).sum()<4000);
    }

    private static ToolRegistry registry(){ToolRegistry registry=new ToolRegistry(new OutputLimiter(2000));register(registry,"plugin_health","inspection");register(registry,"get_graph_summary","inspection");register(registry,"get_selection","inspection");register(registry,"list_columns","inspection");register(registry,"column_value_frequencies","inspection");register(registry,"list_metric_capabilities","statistics");register(registry,"rank_nodes_by_metric","statistics");register(registry,"compute_modularity","statistics");register(registry,"get_top_degree_nodes","statistics");register(registry,"color_nodes","appearance");register(registry,"filter_by_degree","filters");register(registry,"run_layout","layout");register(registry,"get_layout_properties","layout");register(registry,"save_project","project");register(registry,"add_node","graph");return registry;}
    private static void register(ToolRegistry registry,String name,String category){ToolDefinition definition=new ToolDefinition(name,name,name,JsonSchemas.object(),ToolRisk.READ_ONLY,category,false,1000);registry.register(new GephiTool(){public ToolDefinition definition(){return definition;}public ToolResult execute(JsonObject arguments,ToolContext context){return ToolResult.success(new JsonObject(),"ok");}});}
}
