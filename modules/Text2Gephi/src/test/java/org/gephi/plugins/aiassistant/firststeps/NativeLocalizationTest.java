package org.gephi.plugins.aiassistant.firststeps;

import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.prefs.Preferences;
import javax.swing.*;
import org.gephi.firststeps.*;
import org.junit.jupiter.api.Test;
import org.openide.util.NbBundle;
import static org.junit.jupiter.api.Assertions.*;

class NativeLocalizationTest {
    private static final List<Locale> LOCALES=List.of(Locale.US,Locale.FRANCE,Locale.SIMPLIFIED_CHINESE,Locale.ITALY,Locale.GERMANY);
    private static Properties properties(String path)throws Exception{
        Properties result=new Properties();try(var in=NativeLocalizationTest.class.getResourceAsStream(path)){assertNotNull(in,path);result.load(new InputStreamReader(in,StandardCharsets.UTF_8));}return result;
    }
    @Test void allNativeBundlesAreCompleteAndMatchStandaloneWorkflow()throws Exception{
        Locale original=Locale.getDefault();try{
            var ui=properties("/org/gephi/plugins/aiassistant/firststeps/Bundle.properties");
            var authored=properties("/org/gephi/firststeps/Bundle.properties");
            Workflow standalone=Workflow.load();
            for(Locale locale:LOCALES){
                Locale.setDefault(locale);String lang=I18n.language();
                assertEquals(ui.keySet(),properties("/org/gephi/plugins/aiassistant/firststeps/Bundle_"+lang+".properties").keySet());
                assertEquals(authored.keySet(),properties("/org/gephi/firststeps/Bundle_"+lang+".properties").keySet());
                for(String key:ui.stringPropertyNames())assertFalse(I18n.text(key).isBlank(),lang+":"+key);
                Workflow nativeWorkflow=I18n.workflow();
                for(var step:nativeWorkflow.steps()){
                    assertEquals(standalone.step(step.id()).copy(lang),step.copy(lang));
                    assertEquals(Set.copyOf(Workflow.LANGUAGES),step.content().keySet());
                    for(var choice:step.choices())assertEquals(standalone.choice(step.id(),choice.id()).label(lang),choice.label(lang));
                }
                var metadata=NbBundle.getBundle("org.gephi.plugins.aiassistant.Bundle",locale,I18n.class.getClassLoader());
                assertEquals(FirstStepsPanel.NAME,metadata.getString("OpenIDE-Module-Name"));
                assertFalse(metadata.getString("OpenIDE-Module-Short-Description").contains("routing"));
                assertFalse(metadata.getString("OpenIDE-Module-Long-Description").contains("operator-funded"));
            }
            assertEquals(properties("/org/gephi/firststeps/Bundle_zh.properties"),properties("/org/gephi/firststeps/Bundle_zh_CN.properties"));
        }finally{Locale.setDefault(original);}
    }
    @Test void localeComesFromGephiNotTheOldFrenchPreference()throws Exception{
        Locale original=Locale.getDefault();Preferences preferences=Preferences.userRoot().node("org/gephi/plugins/text2gephi/firststeps");String old=preferences.get("locale",null);
        try{
            preferences.put("locale","fr");
            String[] settings={"Settings","Réglages","设置","Impostazioni","Einstellungen"};
            for(int i=0;i<LOCALES.size();i++){
                Locale.setDefault(LOCALES.get(i));assertEquals(settings[i],I18n.text("ui.settings"));String expected=Workflow.language(LOCALES.get(i));
                SwingUtilities.invokeAndWait(()->{
                    FirstStepsPanel panel=new FirstStepsPanel();try{
                        var field=FirstStepsPanel.class.getDeclaredField("locale");field.setAccessible(true);assertEquals(expected,field.get(panel));
                        var objective=FirstStepsPanel.class.getDeclaredField("objective");objective.setAccessible(true);assertEquals(I18n.workflow().step("start").copy(expected).title(),((JTextArea)objective.get(panel)).getText());
                        assertFalse(components(panel).stream().anyMatch(c->c instanceof JComboBox<?>));
                        var submit=FirstStepsPanel.class.getDeclaredField("submit");submit.setAccessible(true);assertEquals(I18n.text("ui.submit"),((JButton)submit.get(panel)).getText());
                    }catch(ReflectiveOperationException e){throw new AssertionError(e);}finally{panel.close();}
                });
            }
            assertEquals("fr",preferences.get("locale",null)); // preserve the old setting without using it
        }finally{Locale.setDefault(original);if(old==null)preferences.remove("locale");else preferences.put("locale",old);}
    }
    private static List<Component> components(Container parent){List<Component> result=new ArrayList<>();for(Component c:parent.getComponents()){result.add(c);if(c instanceof Container child)result.addAll(components(child));}return result;}
    @Test void regionAliasesFallbackAndResultFormattingAreLocalized(){
        Locale original=Locale.getDefault();try{
            for(Locale locale:LOCALES){
                Locale.setDefault(locale);
                assertFalse(I18n.error("WORKSPACE_CHANGED").contains("WORKSPACE_CHANGED"));
                assertEquals(I18n.text("ui.result.layout"),I18n.detail("layout","ForceAtlas2 / 25"));
                assertFalse(I18n.detail("layout","ForceAtlas2 / 25").contains(" / "));
                assertFalse(I18n.detail("communities","3 / COMPUTED_VISIBLE").contains("COMPUTED_VISIBLE"));
                assertEquals("/tmp/user-file.svg",I18n.detail("exportSvg","/tmp/user-file.svg"));
            }
            Locale.setDefault(Locale.forLanguageTag("zh-Hans-CN"));assertEquals("zh",I18n.language());assertEquals("设置",I18n.text("ui.settings"));
            Locale.setDefault(Locale.forLanguageTag("es-ES"));assertEquals("en",I18n.language());assertEquals("Settings",I18n.text("ui.settings"));
            assertEquals("Welcome",I18n.workflow().step("start").copy("unknown").title());
        }finally{Locale.setDefault(original);}
    }
}
