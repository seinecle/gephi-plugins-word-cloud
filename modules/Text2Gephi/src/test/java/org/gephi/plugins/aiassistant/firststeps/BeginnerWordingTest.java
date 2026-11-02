package org.gephi.plugins.aiassistant.firststeps;

import java.util.*;
import java.util.regex.Pattern;
import javax.swing.*;
import org.gephi.firststeps.Workflow;
import org.junit.jupiter.api.Test;
import org.openide.util.NbBundle;
import static org.junit.jupiter.api.Assertions.*;

class BeginnerWordingTest {
    @Test void workflowUsesEverydayWordsInAllFiveLanguages(){
        Workflow workflow=Workflow.load();
        Map<String,String> forbidden=Map.of(
            "fr","\\b(graphes?|nœuds?|noeuds?|degrés?|modularité|communautés?|itérations?)\\b",
            "en","\\b(graphs?|nodes?|edges?|degree|modularity|communities|iterations?)\\b",
            "it","\\b(graf[oi]|nod[oi]|grad[oi]|modularità|comunità|iterazion[ei])\\b",
            "de","\\b(Graph(?:en)?|Knoten|Kanten|Grad|Modularität|Gemeinschaften|Iterationen)\\b",
            "zh","节点|有向图|无向图|图结构|迭代|模块度|度数|社群");
        for(String lang:Workflow.LANGUAGES){
            Pattern pattern=Pattern.compile(forbidden.get(lang),Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
            for(var step:workflow.steps()){
                var copy=step.copy(lang);
                var texts=new ArrayList<>(List.of(copy.title(),copy.text(),copy.why()));
                step.choices().forEach(c->texts.add(c.label(lang)));
                for(String text:texts){
                    // Gephi's real control captions stay exact so a beginner can locate them.
                    String prose=text.replace("« Ajouter un nœud »","").replace("“Add node”","").replace("“Add edge”","").replace("“Edges table”","");
                    assertFalse(pattern.matcher(prose).find(),lang+" / "+step.id()+": "+text);
                }
            }
            ResourceBundle ui=NbBundle.getBundle(I18n.class.getPackageName()+".Bundle",Locale.forLanguageTag(lang),I18n.class.getClassLoader());
            for(String key:ui.keySet()){
                String prose=ui.getString(key).replace("« Ajouter un nœud »","").replace("“Add node”","");
                assertFalse(pattern.matcher(prose).find(),lang+" / "+key+": "+prose);
            }
        }
    }
    @Test void simpleSizeChoicesKeepTheirExactActionsAndSafety(){
        Workflow w=Workflow.load();
        assertEquals("degree",w.choice("sizes","total").action());
        assertEquals("inDegree",w.choice("sizes","incoming").action());
        assertEquals("outDegree",w.choice("sizes","outgoing").action());
        assertEquals("Compter tous les liens",w.choice("sizes","total").label("fr"));
        assertEquals("Compter les liens qui arrivent",w.choice("sizes","incoming").label("fr"));
        assertEquals("Compter les liens qui partent",w.choice("sizes","outgoing").label("fr"));
        assertTrue(w.step("sizes").copy("fr").text().contains("Plus un élément a de liens, plus il apparaîtra grand."));
        assertTrue(w.step("sizes").copy("fr").text().contains("aucun lien n’est supprimé"));
        assertFalse(w.step("sizes").copy("fr").text().contains("8–28"));
        assertFalse(w.step("sizes").copy("fr").text().contains("valeurs égales"));
    }
    @Test void freeTextUsesTheRequestedSentenceAndDisclosureRemainsInSettings()throws Exception{
        Locale original=Locale.getDefault();try{
            for(String lang:Workflow.LANGUAGES){
                Locale.setDefault(Locale.forLanguageTag(lang));
                assertFalse(I18n.text("ui.privacy").contains("TypeSafe"));
                assertEquals(I18n.text("ui.privacy"),I18n.text("ui.privacy.initial"));
                assertFalse(I18n.text("ui.settings.info").contains("TypeSafe"));
                assertTrue(I18n.text("ui.settings.sent").contains("TypeSafe"));
                assertFalse(I18n.text("ui.visible.counts",3,2).contains(" / "));
            }
            Locale.setDefault(Locale.FRANCE);
            String expected="Ecrivez ici ce que vous souhaitez accomplir sur le réseau";
            assertEquals(expected,I18n.text("ui.privacy"));
            SwingUtilities.invokeAndWait(()->{
                FirstStepsPanel panel=new FirstStepsPanel();try{
                    var f=FirstStepsPanel.class.getDeclaredField("privacy");f.setAccessible(true);
                    var url=FirstStepsPanel.class.getDeclaredField("serviceUrl");url.setAccessible(true);
                    assertEquals(((String)url.get(panel)).isBlank()?I18n.text("ui.text.offline"):expected,((JTextArea)f.get(panel)).getText());
                    assertEquals("Affichés : 3 éléments et 2 liens",I18n.text("ui.visible.counts",3,2));
                }catch(ReflectiveOperationException e){throw new AssertionError(e);}finally{panel.close();}
            });
        }finally{Locale.setDefault(original);}
    }
}
