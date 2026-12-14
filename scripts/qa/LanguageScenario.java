package qa;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.imageio.ImageIO;
import org.gephi.firststeps.*;
import org.gephi.graph.api.GraphModel;
import org.gephi.graph.api.Node;
import org.gephi.project.api.ProjectController;
import org.gephi.plugins.aiassistant.firststeps.*;
import org.openide.util.NbBundle;
import org.openide.modules.ModuleInfo;
import org.openide.util.Lookup;
import org.openide.windows.*;

public final class LanguageScenario {
    static Path out=Path.of(System.getProperty("i18n.qa.output"));static List<String> checks=new ArrayList<>();
    static void ok(boolean value,String name){if(!value)throw new AssertionError(name);checks.add("PASS: "+name);}
    static <T>T edt(Callable<T> f)throws Exception{FutureTask<T> task=new FutureTask<>(f);SwingUtilities.invokeLater(task);return task.get(20,TimeUnit.SECONDS);}
    static Object field(Object p,String name)throws Exception{Field f=p.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(p);}
    static List<Component> components(Container parent){List<Component> r=new ArrayList<>();for(Component c:parent.getComponents()){r.add(c);if(c instanceof Container child)r.addAll(components(child));}return r;}
    static void restore(FirstStepsPanel p,String step)throws Exception{((Session)field(p,"session")).restore(step);Method m=p.getClass().getDeclaredMethod("render");m.setAccessible(true);m.invoke(p);}
    static void shot(FirstStepsPanel p,String name)throws Exception{
        Thread.sleep(350);
        Rectangle bounds=edt(()->new Rectangle(p.getLocationOnScreen(),p.getSize()));
        ImageIO.write(new Robot().createScreenCapture(bounds),"png",out.resolve(name+".png").toFile());
        edt(()->{checkTextLayout(p);return null;});
    }
    static void checkTextLayout(FirstStepsPanel p)throws Exception{
        JPanel choices=(JPanel)field(p,"choices");
        for(Component c:choices.getComponents())if(c instanceof JButton button){
            JTextArea text=(JTextArea)button.getClientProperty("wrappedLabel");
            ok(text.getWidth()>0&&text.getHeight()>=text.getPreferredSize().height,"wrapped choice has no clipped lines: "+button.getAccessibleContext().getAccessibleName());
            ok(button.getX()+button.getWidth()<=choices.getWidth(),"choice fits narrow viewport");
        }
        for(Component c:components(p))if(c instanceof JTextArea text&&text.isShowing()&&!text.getText().isBlank()&&!text.isEditable()){
            var last=text.modelToView2D(text.getDocument().getLength());
            ok(last!=null&&last.getMaxY()<=text.getHeight(),"read-only text is fully laid out");
        }
        JPanel card=(JPanel)field(p,"card");
        for(Component c:components(card))if(c.isShowing()){
            Container parent=c.getParent();
            if(parent instanceof JViewport)continue; // Long editable drafts intentionally scroll.
            if(c.getY()+c.getHeight()>parent.getHeight()){
                StringBuilder log=new StringBuilder();
                for(Component x:components(card))log.append(x.getClass().getSimpleName()).append(" bounds=").append(x.getBounds()).append(" preferred=").append(x.getPreferredSize()).append(" max=").append(x.getMaximumSize()).append(" visible=").append(x.isShowing()).append(x instanceof JTextArea t?" text="+t.getText():"").append("\n");
                Files.writeString(out.resolve("layout-error.txt"),log.toString());
            }
            ok(c.getY()+c.getHeight()<=parent.getHeight(),"content fits its parent: "+c.getClass().getSimpleName()+" bounds="+c.getBounds()+" parent="+parent.getSize());
        }
    }
    static JDialog dialog(String title)throws Exception{for(int i=0;i<60;i++){JDialog d=edt(()->{for(Window w:Window.getWindows())if(w instanceof JDialog x&&x.isVisible()&&Objects.equals(x.getTitle(),title))return x;return null;});if(d!=null)return d;Thread.sleep(100);}throw new AssertionError("dialog missing: "+title);}
    static void invokeDialog(FirstStepsPanel p,String method)throws Exception{
        SwingUtilities.invokeLater(()->{try{Method m=p.getClass().getDeclaredMethod(method);m.setAccessible(true);m.invoke(p);}catch(Exception e){throw new RuntimeException(e);}});
    }
    static void dialogShot(JDialog dialog,String name)throws Exception{
        Thread.sleep(350);
        Rectangle bounds=edt(()->new Rectangle(dialog.getLocationOnScreen(),dialog.getSize()));
        ImageIO.write(new Robot().createScreenCapture(bounds),"png",out.resolve(name+".png").toFile());
        edt(()->{
            for(Component c:components(dialog))if(c.isShowing()){
                if(c instanceof JTextArea text&&!text.getText().isBlank()){
                    var end=text.modelToView2D(text.getDocument().getLength());
                    ok(end!=null&&end.getMaxY()<=text.getHeight(),"settings text fully laid out");
                    ok(text.getFont().canDisplayUpTo(text.getText())==-1,"settings font covers native language");
                }
                Container parent=c.getParent();
                if(!(parent instanceof JViewport))ok(c.getY()+c.getHeight()<=parent.getHeight(),"settings content fits parent: "+c.getClass().getSimpleName());
            }
            return null;
        });
    }
    static AbstractButton button(JDialog dialog,String caption)throws Exception{
        if(!SwingUtilities.isEventDispatchThread())return edt(()->button(dialog,caption));
        return components(dialog).stream().filter(c->c instanceof AbstractButton)
            .map(c->(AbstractButton)c).filter(c->caption.equals(c.getAccessibleContext().getAccessibleName())).findFirst().orElseThrow();
    }
    public static void run()throws Exception{
        Files.createDirectories(out);String lang=System.getProperty("i18n.qa.language");
        ok(lang.equals(Locale.getDefault().getLanguage()),"native Gephi launcher locale: "+Locale.getDefault());
        edt(()->{for(Window w:Window.getWindows())if(w instanceof JDialog&&w.isVisible())w.dispose();return null;});
        for(TopComponent tc:edt(()->new ArrayList<>(TopComponent.getRegistry().getOpened())))if(tc.getClass().getName().toLowerCase(Locale.ROOT).contains("welcome"))edt(()->{tc.close();return null;});
        TopComponent top=edt(()->{TopComponent tc=WindowManager.getDefault().findTopComponent("AssistantTopComponent");ok(tc!=null,"registered dock");tc.open();tc.requestActive();return tc;});
        FirstStepsPanel mounted=edt(()->components(top).stream().filter(c->c instanceof FirstStepsPanel).map(c->(FirstStepsPanel)c).findFirst().orElseThrow());
        for(int i=0;i<80&&(boolean)edt(()->field(mounted,"busy"));i++)Thread.sleep(100);
        ok(lang.equals(edt(()->field(mounted,"locale"))),"mounted plugin follows host locale");
        Preferences prefs=Preferences.userRoot().node("org/gephi/plugins/text2gephi/firststeps");prefs.put("locale","fr");prefs.put("serviceUrl","");
        // All choices are possible on this real directed network with labels and existing groups.
        ProjectController projects = Lookup.getDefault().lookup(ProjectController.class);
        edt(() -> { projects.newProject(); return null; });
        GraphModel graph = GephiFacts.model(projects.getCurrentWorkspace());
        var groups = graph.getNodeTable().addColumn("modularity_class", Integer.class);
        Node alice = graph.factory().newNode("a");
        Node bob = graph.factory().newNode("b");
        for (Node node : List.of(alice, bob)) {
            node.setLabel(node == alice ? "Alice" : "Bob");
            graph.getGraph().addNode(node);
            node.setAttribute(groups, 0);
        }
        graph.getGraph().addEdge(graph.factory().newEdge(alice, bob, true));
        FirstStepsPanel p=edt(FirstStepsPanel::new);
        JFrame frame=edt(()->{JFrame f=new JFrame("Native Gephi localization QA");f.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);f.add(p);f.setBounds(20,20,320,850);f.setVisible(true);return f;});
        for(int i=0;i<80&&(boolean)edt(()->field(p,"busy"));i++)Thread.sleep(100);
        ResourceBundle ui=NbBundle.getBundle("org.gephi.plugins.aiassistant.firststeps.Bundle",Locale.getDefault(),p.getClass().getClassLoader());
        ResourceBundle authored=NbBundle.getBundle("org.gephi.firststeps.Bundle",Locale.getDefault(),p.getClass().getClassLoader());
        ok(lang.equals(edt(()->field(p,"locale"))),"old saved French preference ignored without changing host locale");
        ok(!edt(()->components(p).stream().anyMatch(c->c instanceof JComboBox<?>)),"no independent plugin language selector");
        for(String[] pair:new String[][]{{"submit","ui.submit"},{"back","ui.back"},{"help","ui.help"},{"start","ui.changeGoal"},{"check","ui.recheck"},{"stop","ui.stop"},{"optional","ui.optional"}}){
            ok(edt(()->((AbstractButton)field(p,pair[0])).getText()).equals(ui.getString(pair[1])),"native button "+pair[1]);
        }
        Workflow workflow=(Workflow)edt(()->field(p,"workflow"));
        for(var step:workflow.steps()){
            edt(()->{restore(p,step.id());return null;});Thread.sleep(80);
            ok(edt(()->((JTextArea)field(p,"objective")).getText()).equals(authored.getString("step."+step.id()+".title")),"rendered step "+step.id());
            for(var c:step.choices())ok(edt(()->components((JPanel)field(p,"choices")).stream().filter(x->x instanceof JButton).anyMatch(x->c.label(lang).equals(x.getAccessibleContext().getAccessibleName()))),"rendered choice "+step.id()+"/"+c.id());
        }
        for(int width:new int[]{320,240}){
            edt(()->{frame.setSize(width,850);restore(p,"start");return null;});Thread.sleep(300);shot(p,"start-"+width);
            edt(()->{restore(p,"layout");return null;});Thread.sleep(300);shot(p,"layout-"+width);
            edt(()->{restore(p,"sizes");return null;});Thread.sleep(300);shot(p,"sizes-"+width);
            edt(()->{restore(p,"communities");return null;});Thread.sleep(300);shot(p,"groups-"+width);
            edt(()->{restore(p,"start");((JToggleButton)field(p,"optional")).doClick();return null;});Thread.sleep(300);shot(p,"text-"+width);
            ok(edt(()->((JTextArea)field(p,"privacy")).getText()).equals(ui.getString("ui.text.offline")),"offline explanation at "+width+"px");
            edt(()->{((JTextArea)field(p,"draft")).setText("word ".repeat(101));return null;});shot(p,"text-limit-"+width);
            ok(edt(()->!((JButton)field(p,"submit")).isEnabled()&&((JTextArea)field(p,"draft")).getText().equals("word ".repeat(101))),"over-limit draft preserved, readable counter, no submission at "+width+"px");
            edt(()->{((JTextArea)field(p,"draft")).setText("");return null;});
            edt(()->{((JToggleButton)field(p,"optional")).doClick();return null;});
            ok(edt(()->components(p).stream().filter(x->x instanceof JTextArea).allMatch(x->x.getFont().canDisplayUpTo(((JTextArea)x).getText())==-1)),"default host font displays localized text at "+width+"px");
        }
        edt(()->{restore(p,"start");frame.setSize(320,850);return null;});
        String beforeHelp=edt(()->((Session)field(p,"session")).step());
        // Exercise the real Help button: no redundant popup menu before the dialog.
        SwingUtilities.invokeLater(()->{try{((JButton)field(p,"help")).doClick();}catch(Exception ex){throw new RuntimeException(ex);}});
        JDialog help=dialog(ui.getString("ui.help.title"));
        ok(edt(help::getTitle).equals(ui.getString("ui.help.title")),"native help dialog title");
        ok(edt(()->components(help).stream().filter(x->x instanceof JTextArea).anyMatch(x->((JTextArea)x).getText().contains(workflow.step("start").copy(lang).why()))),"localized Why content");
        dialogShot(help,"help");
        ok(edt(()->components(help).stream().filter(x->x instanceof JToggleButton).map(x->(JToggleButton)x).noneMatch(AbstractButton::isSelected)),"help details start collapsed");
        for(var choice:workflow.step("start").choices())ok(edt(()->components(help).stream().filter(x->x instanceof JTextArea).map(x->(JTextArea)x).anyMatch(x->x.getText().contains(choice.label(lang)))),"help shows every available option, not a guessed recommendation");
        for(String key:List.of("ui.help.instructions","ui.help.network","ui.help.resources"))edt(()->{button(help,ui.getString(key)).doClick();return null;});
        dialogShot(help,"help-details");
        ok(edt(()->button(help,ui.getString("ui.help.source.tutorials")).getToolTipText()).equals(workflow.step("start").provenance()),"help resource is a named link with exact provenance");
        edt(()->{button(help,ui.getString("ui.help.return")).doClick();return null;});
        ok(edt(()->((Session)field(p,"session")).step()).equals(beforeHelp),"help disclosures and closing do not navigate or execute actions");
        edt(()->{restore(p,"layout");return null;});invokeDialog(p,"showHelp");JDialog layoutHelp=dialog(ui.getString("ui.help.title"));
        dialogShot(layoutHelp,"help-layout");
        ok(edt(()->components(layoutHelp).stream().filter(x->x instanceof JTextArea).map(x->(JTextArea)x).anyMatch(x->x.getText().equals(workflow.step("layout").copy(lang).why()))),"help is contextual to the current step");
        edt(()->{layoutHelp.dispose();restore(p,"start");return null;});
        invokeDialog(p,"configure");JDialog config=dialog(ui.getString("ui.settings"));
        ok(edt(()->components(config).stream().filter(x->x instanceof JTextArea).anyMatch(x->((JTextArea)x).getText().contains(ui.getString("ui.language.native")))),"settings explain native language selection");
        JTextField address=edt(()->components(config).stream().filter(x->x instanceof JTextField).map(x->(JTextField)x).findFirst().orElseThrow());
        ok(!edt(address::isShowing),"technical endpoint hidden by default");
        ok(!edt(()->((JCheckBox)button(config,ui.getString("ui.settings.online"))).isSelected()),"saved offline choice preserved");
        dialogShot(config,"settings");
        AbstractButton advanced=button(config,ui.getString("ui.settings.advanced"));
        edt(()->{advanced.doClick();return null;});dialogShot(config,"settings-advanced");
        ok(edt(address::isShowing),"endpoint is available in advanced settings");
        AbstractButton about=button(config,ui.getString("ui.about"));
        edt(()->{about.doClick();return null;});dialogShot(config,"settings-about");
        ok(edt(()->button(config,ui.getString("ui.settings.original")).getToolTipText()).equals("https://github.com/MattArtzAnthro/gephi-ai"),"original project is a named link, not raw URL copy");
        // Cancel must not apply an unsaved enable/edit. No text or links are submitted.
        AbstractButton online=button(config,ui.getString("ui.settings.online"));
        edt(()->{online.doClick();address.setText("https://example.invalid/v1/intent");button(config,ui.getString("ui.settings.cancel")).doClick();return null;});
        ok(prefs.get("serviceUrl","missing").isBlank(),"Cancel does not apply connection changes");
        invokeDialog(p,"configure");JDialog validation=dialog(ui.getString("ui.settings"));
        AbstractButton enable=button(validation,ui.getString("ui.settings.online"));
        JTextField edited=edt(()->components(validation).stream().filter(x->x instanceof JTextField).map(x->(JTextField)x).findFirst().orElseThrow());
        edt(()->{enable.doClick();edited.setText("https://example.invalid/other");button(validation,ui.getString("ui.settings.save")).doClick();return null;});dialogShot(validation,"settings-invalid");
        ok(edt(validation::isVisible)&&prefs.get("serviceUrl","missing").isBlank(),"invalid address keeps dialog open and preferences unchanged");
        ok(edt(()->{
            JViewport viewport=(JViewport)SwingUtilities.getAncestorOfClass(JViewport.class,edited);
            Rectangle field=SwingUtilities.convertRectangle(edited,new Rectangle(0,0,edited.getWidth(),edited.getHeight()),viewport);
            return new Rectangle(0,0,viewport.getWidth(),viewport.getHeight()).contains(field);
        }),"invalid address is scrolled into view for correction");
        edt(()->{edited.setText("https://example.invalid/v1/intent");button(validation,ui.getString("ui.settings.save")).doClick();return null;});
        ok(prefs.get("serviceUrl","").equals("https://example.invalid/v1/intent"),"Save applies a valid address without contacting it");
        invokeDialog(p,"configure");JDialog offline=dialog(ui.getString("ui.settings"));
        edt(()->{button(offline,ui.getString("ui.settings.online")).doClick();button(offline,ui.getString("ui.settings.save")).doClick();((JTextArea)field(p,"draft")).setText("test draft");return null;});
        ok(prefs.get("serviceUrl","missing").isBlank()&&prefs.get("configuredServiceUrl","").equals("https://example.invalid/v1/intent"),"offline mode remembers the configured address");
        ok(edt(()->!((JButton)field(p,"submit")).isEnabled()&&((JTextArea)field(p,"draft")).getText().equals("test draft")),"offline draft remains editable with submission disabled");
        ModuleInfo info=Lookup.getDefault().lookupAll(ModuleInfo.class).stream().filter(m->m.getCodeNameBase().equals("org.gephi.plugins.text2gephi")).findFirst().orElseThrow();
        ResourceBundle meta=NbBundle.getBundle("org.gephi.plugins.aiassistant.Bundle",Locale.getDefault(),p.getClass().getClassLoader());
        ok(meta.getString("OpenIDE-Module-Short-Description").equals(info.getLocalizedAttribute("OpenIDE-Module-Short-Description")),"actual installed module description is localized");
        edt(()->{p.close();frame.dispose();return null;});
        Files.writeString(out.resolve("report.txt"),String.join("\n",checks)+"\n");Files.writeString(out.resolve("done"),"PASS: "+checks.size()+" assertions, no submitted text / provider calls\n");
    }
}
