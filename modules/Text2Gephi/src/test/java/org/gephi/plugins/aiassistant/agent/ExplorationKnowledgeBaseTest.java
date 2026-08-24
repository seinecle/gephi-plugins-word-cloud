package org.gephi.plugins.aiassistant.agent;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ExplorationKnowledgeBaseTest {
    private final ExplorationKnowledgeBase knowledge = new ExplorationKnowledgeBase();

    @Test void broadAnalysisRetrievesPlanningButNotUnrelatedSpecialCases() {
        String guidance=knowledge.guidance("Analyse ce graphe et donne-moi les principaux enseignements");
        assertTrue(guidance.contains("[core]"));
        assertTrue(guidance.contains("[baseline_workflow]"));
        assertTrue(guidance.contains("[analysis]"));
        assertTrue(guidance.contains("[communities]"));
        assertFalse(guidance.contains("[semantic]"));
        assertTrue(guidance.contains("Gephi Tutorials"));
    }

    @Test void readabilityRequestRetrievesAnActionableVisualWorkflow() {
        String guidance=knowledge.guidance("Rends ce graphe lisible et beau");
        assertTrue(guidance.contains("[readability]"));
        assertTrue(guidance.contains("ForceAtlas2"));
        assertTrue(guidance.contains("properties.adjustSizes=true"));
        assertTrue(guidance.contains("properties.scaleFactor=2.0"));
        assertTrue(guidance.contains("compute_modularity"));
        assertTrue(guidance.contains("color_nodes_by_partition"));
        assertTrue(guidance.contains("size_nodes_by_ranking"));
        assertTrue(guidance.contains("column_value_frequencies"));
        assertTrue(guidance.contains("get_top_degree_nodes"));
        assertTrue(guidance.contains("number of non-null communities"));
        assertTrue(guidance.contains("every node tied for that maximum"));
        assertTrue(guidance.contains("Do not export unless requested"));
    }

    @Test void specializedRequestsRetrieveOnlyRelevantKnowledge() {
        String semantic=knowledge.guidance("Explore ce réseau sémantique de co-occurrences");
        assertTrue(semantic.contains("[semantic]"));
        String communities=knowledge.guidance("Color the groups already present");
        assertTrue(communities.contains("modularity_class"));
        assertFalse(communities.contains("[readability]"));
        assertTrue(knowledge.guidance("Tu m'entends ?").isEmpty());
    }

    @Test void equivalentBroadWordingActivatesTheSameBaselineButNarrowFactsDoNot() {
        for(String request:java.util.List.of("Améliore la visualisation","Prépare ce graphe","Nettoie et organise ce réseau","Make this graph presentable","Tidy up the network")){
            assertTrue(knowledge.guidance(request).contains("[baseline_workflow]"),request);
        }
        assertTrue(knowledge.guidance("Donne uniquement le degré moyen").isEmpty());
    }
}
