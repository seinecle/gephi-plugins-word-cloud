package qa;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import javax.swing.*;
import javax.imageio.ImageIO;
import org.gephi.graph.api.*;
import org.gephi.project.api.*;
import org.gephi.io.importer.api.*;
import org.gephi.io.importer.spi.*;
import org.gephi.io.processor.spi.Processor;
import org.openide.util.Lookup;
import org.openide.windows.TopComponent;
import org.openide.windows.WindowManager;
import org.gephi.firststeps.*;
import org.gephi.plugins.aiassistant.firststeps.*;
import org.gephi.plugins.aiassistant.provider.CancellationToken;

public final class DesktopScenario {
    static Path out=Path.of("target/qa");static List<String> report=new ArrayList<>();static FirstStepsPanel panel;
    static void ok(boolean value,String message){if(!value)throw new AssertionError(message);report.add("PASS: "+message);}
    static <T>T edt(Callable<T> run)throws Exception{FutureTask<T> task=new FutureTask<>(run);SwingUtilities.invokeLater(task);return task.get(20,TimeUnit.SECONDS);}
    static Session session()throws Exception{Field f=FirstStepsPanel.class.getDeclaredField("session");f.setAccessible(true);return (Session)f.get(panel);}
    static boolean busy()throws Exception{Field f=FirstStepsPanel.class.getDeclaredField("busy");f.setAccessible(true);return f.getBoolean(panel);}
    static void idle()throws Exception{Thread.sleep(250);for(int i=0;i<200;i++){if(!edt(()->busy()))return;Thread.sleep(100);}throw new AssertionError("panel did not become idle");}
    static List<Component> components(java.awt.Container c){List<Component> result=new ArrayList<>();for(Component x:c.getComponents()){result.add(x);if(x instanceof java.awt.Container child)result.addAll(components(child));}return result;}
    static void click(String text)throws Exception{
        boolean found=false;
        for(int attempt=0;attempt<100&&!found;attempt++){
            found=edt(()->{for(Component c:components(panel))if(c instanceof JButton b){String a=b.getAccessibleContext().getAccessibleName();if(text.equals(a)&&b.isEnabled()){b.doClick();return true;}}return false;});
            if(!found)Thread.sleep(50);
        }
        if(!found){Files.writeString(out.resolve("missing-button.txt"),edt(()->{StringBuilder s=new StringBuilder("step="+session().step()+" busy="+busy()+"\n");for(Component c:components(panel))if(c instanceof JButton b)s.append(b.getAccessibleContext().getAccessibleName()).append(" enabled=").append(b.isEnabled()).append("\n");return s.toString();}));}
        ok(found,"button available: "+text);idle();
    }
    static String status() throws Exception {
        return edt(() -> {
            Field field = FirstStepsPanel.class.getDeclaredField("status");
            field.setAccessible(true);
            return ((JTextArea) field.get(panel)).getText();
        });
    }
    static boolean offered(String caption) throws Exception {
        return edt(() -> components(panel).stream().anyMatch(c -> c instanceof JButton b && b.isEnabled()
                && caption.equals(b.getAccessibleContext().getAccessibleName())));
    }
    static void start()throws Exception{click("Change goal");}
    static void screenshot(String name)throws Exception{Thread.sleep(300);BufferedImage image=new Robot().createScreenCapture(new Rectangle(Toolkit.getDefaultToolkit().getScreenSize()));ImageIO.write(image,"png",out.resolve(name).toFile());}
    static void panelShot(FirstStepsPanel p,String name)throws Exception{edt(()->{BufferedImage b=new BufferedImage(p.getWidth(),p.getHeight(),BufferedImage.TYPE_INT_RGB);Graphics2D g=b.createGraphics();p.printAll(g);g.dispose();ImageIO.write(b,"png",out.resolve(name).toFile());return null;});}
    static JDialog fileChooser()throws Exception{
        for(int i=0;i<100;i++){JDialog d=edt(()->{for(Window w:Window.getWindows())if(w instanceof JDialog x&&x.isVisible()&&components(x).stream().anyMatch(c->c instanceof JFileChooser))return x;return null;});if(d!=null)return d;Thread.sleep(100);}throw new AssertionError("native file chooser missing");
    }
    static void chooseFileLater(){SwingUtilities.invokeLater(()->{for(Component component:components(panel))if(component instanceof JButton b&&"Choose a file…".equals(b.getAccessibleContext().getAccessibleName())&&b.isEnabled()){b.doClick();break;}});}
    static JDialog componentDialog(String classPart)throws Exception{
        for(int i=0;i<150;i++){JDialog d=edt(()->{for(Window w:Window.getWindows())if(w instanceof JDialog x&&x.isVisible()&&components(x).stream().anyMatch(c->c.getClass().getName().contains(classPart)))return x;return null;});if(d!=null)return d;Thread.sleep(100);}Files.writeString(out.resolve("native-dialog-controls.txt"),edt(()->{StringBuilder log=new StringBuilder();for(Window w:Window.getWindows())if(w.isVisible()){log.append(w.getClass().getName()).append(" ").append(w instanceof JDialog d?d.getTitle():"").append("\n");for(Component c:components(w)){log.append(c.getClass().getName()).append(" ");if(c instanceof AbstractButton b)log.append(b.getText()).append(" enabled=").append(b.isEnabled());if(c instanceof JLabel l)log.append(l.getText());if(c instanceof JComboBox<?> cb)for(int i=0;i<cb.getItemCount();i++)log.append(" OPTION=").append(cb.getItemAt(i));log.append("\n");}}return log.toString();}));screenshot("native-csv-failure.png");throw new AssertionError("native component dialog missing: "+classPart);
    }
    static void pressLater(JDialog d,String caption)throws Exception{
        JButton b=edt(()->{for(Component c:components(d))if(c instanceof JButton x&&x.isEnabled()&&x.getText()!=null&&x.getText().replace("&","").toLowerCase(Locale.ROOT).contains(caption.toLowerCase(Locale.ROOT)))return x;return null;});
        if(b==null){Files.writeString(out.resolve("native-dialog-controls.txt"),edt(()->{StringBuilder log=new StringBuilder(d.getTitle()+"\n");for(Component c:components(d)){if(c instanceof AbstractButton x)log.append(c.getClass().getName()).append(" ").append(x.getText()).append(" enabled=").append(x.isEnabled()).append("\n");if(c instanceof JComboBox<?> x)for(int i=0;i<x.getItemCount();i++)log.append("OPTION ").append(x.getItemAt(i)).append("\n");}return log.toString();}));throw new AssertionError("native button missing: "+caption);}
        SwingUtilities.invokeLater(b::doClick);Thread.sleep(300);
    }
    static void importCsvGui(String file, int people, int links)throws Exception{
        start();click("I have a network: help me open it in Gephi.");Workspace original=GephiFacts.current();chooseFileLater();JDialog chooser=fileChooser();
        edt(()->{for(Component c:components(chooser))if(c instanceof JFileChooser fc){fc.setSelectedFiles(new File[]{Path.of(file).toAbsolutePath().toFile()});fc.approveSelection();return null;}throw new AssertionError();});
        JDialog wizard=componentDialog("WizardVisualPanel1CSV");
        edt(()->{boolean edges=false;for(Component c:components(wizard))if(c instanceof JComboBox<?> combo)for(int i=0;i<combo.getItemCount();i++)if("Edges table".equals(combo.getItemAt(i).toString())){combo.setSelectedIndex(i);edges=true;}if(!edges)throw new AssertionError("native edge table option not verified");return null;});Thread.sleep(600);
        ok(edt(()->components(wizard).stream().filter(c->c instanceof JTable).map(c->(JTable)c).anyMatch(t->t.getColumnCount()>=2&&t.getColumnName(0).equals("Source")&&t.getColumnName(1).equals("Target"))),"native CSV wizard previews Source/Target columns");
        pressLater(wizard,"Next");Thread.sleep(400);pressLater(wizard,"Finish");JDialog reportDialog=componentDialog("ReportPanel");
        edt(()->{boolean destination=false;for(Component c:components(reportDialog))if(c instanceof JRadioButton b&&b.getText().toLowerCase(Locale.ROOT).contains("new workspace")){b.setSelected(true);destination=true;}if(!destination)throw new AssertionError("new workspace report control missing");return null;});
        pressLater(reportDialog,"OK");for(int i=0;i<100&&(GephiFacts.current()==original||GephiFacts.inspect(GephiFacts.current()).edges()!=links);i++)Thread.sleep(100);idle();
        ok(GephiFacts.current()!=original&&GephiFacts.inspect(GephiFacts.current()).nodes()==people&&GephiFacts.inspect(GephiFacts.current()).edges()==links,"native CSV wizard/report imports into a new workspace");click("Report read — check the network");ok(session().step().equals("understand"),"Journey B CSV UI success joins common exploration");
    }
    static JDialog dialog(String title)throws Exception{
        for(int i=0;i<100;i++){JDialog d=edt(()->{for(Window w:Window.getWindows())if(w instanceof JDialog x&&x.isVisible()&&(title==null||x.getTitle().contains(title)))return x;return null;});if(d!=null)return d;Thread.sleep(50);}throw new AssertionError("native dialog missing: "+title);
    }
    static void closeOk(JDialog dialog)throws Exception{edt(()->{for(Component c:components(dialog))if(c instanceof JButton b&&b.getText()!=null&&b.getText().equalsIgnoreCase("OK")){b.doClick();return null;}throw new AssertionError("native OK missing");});Thread.sleep(200);}
    static void addNativeNode(String label)throws Exception{
        var helper=org.gephi.datalab.api.DataLaboratoryHelper.getDefault();var action=Lookup.getDefault().lookupAll(org.gephi.datalab.spi.general.GeneralActionsManipulator.class).stream().filter(x->x.getClass().getSimpleName().equals("AddNodeToGraph")).findFirst().orElseThrow();
        SwingUtilities.invokeLater(()->helper.executeManipulator(action));JDialog dialog=dialog("Add node");
        edt(()->{for(Component c:components(dialog))if(c instanceof JTextField text){text.setText(label);return null;}throw new AssertionError("native label field missing");});closeOk(dialog);
    }
    static void addNativeEdge()throws Exception{
        var helper=org.gephi.datalab.api.DataLaboratoryHelper.getDefault();var action=Lookup.getDefault().lookupAll(org.gephi.datalab.spi.general.GeneralActionsManipulator.class).stream().filter(x->x.getClass().getSimpleName().equals("AddEdgeToGraph")).findFirst().orElseThrow();
        SwingUtilities.invokeLater(()->helper.executeManipulator(action));JDialog dialog=dialog("Add edge");
        edt(()->{List<JComboBox<?>> endpoints=new ArrayList<>();for(Component c:components(dialog)){
            if(c instanceof JComboBox<?> combo&&combo.getItemCount()==2&&combo.getItemAt(0).toString().matches(".*(Alice|Bob).*"))endpoints.add(combo);
            if(c instanceof JRadioButton radio&&radio.getText().equals("Undirected"))radio.setSelected(true);
        }if(endpoints.size()!=2)throw new AssertionError("native endpoint selectors not verified");endpoints.get(0).setSelectedIndex(0);endpoints.get(1).setSelectedIndex(1);return null;});closeOk(dialog);
    }
    public static void run()throws Exception{
        Files.createDirectories(out);try{
            edt(()->{for(Window window:Window.getWindows())if(window instanceof JDialog&&window.isVisible())window.dispose();return null;});
            // Host startup welcome/update dialogs are not part of the plugin; close test-only overlays.
            for(TopComponent tc:edt(()->new ArrayList<>(TopComponent.getRegistry().getOpened())))if(tc.getClass().getName().toLowerCase(Locale.ROOT).contains("welcome"))edt(()->{tc.close();return null;});
            var top=edt(()->{TopComponent tc=WindowManager.getDefault().findTopComponent("AssistantTopComponent");if(tc==null)throw new AssertionError("registered top component missing");tc.open();tc.requestActive();return tc;});
            for(Component c:edt(()->components(top)))if(c instanceof FirstStepsPanel p)panel=p;
            ok(panel!=null,"plugin dock is mounted inside Gephi Desktop");idle();
            screenshot("desktop-welcome.png");panelShot(panel,"panel-welcome.png");
            // Actual Unicode draft boundary and unreachable service do not disable local navigation.
            edt(()->{Field f=FirstStepsPanel.class.getDeclaredField("draft");f.setAccessible(true);JTextArea d=(JTextArea)f.get(panel);Field sb=FirstStepsPanel.class.getDeclaredField("submit");sb.setAccessible(true);JButton send=(JButton)sb.get(panel);d.setText("word\u00a0".repeat(101));ok(!send.isEnabled()&&d.getText().equals("word\u00a0".repeat(101)),"101-word Unicode draft preserved with submission disabled");d.setText("word\u00a0".repeat(100));ok(send.isEnabled(),"100-word draft can be submitted");Field url=FirstStepsPanel.class.getDeclaredField("serviceUrl");url.setAccessible(true);url.set(panel,"http://127.0.0.1:1/v1/intent");send.doClick();return null;});
            click("My network is already open in Gephi: help me explore it.");ok(session().step().equals("empty"),"Journey A: empty graph recovers while routing service is unreachable");
            start();click("I don’t have a network yet: help me create one.");
            for(String branch:List.of("Texts","A table of data","An online source","A few people and relationships")){
                click(branch);ok(!session().step().equals("create"),"creation branch: "+branch);start();click("I don’t have a network yet: help me create one.");
            }
            click("Try Les Misérables");ok(session().step().equals("example"),"authored Les Misérables introduction before loading");
            ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);Workspace old=pc.getCurrentWorkspace();int oldNodes=old==null?0:GephiFacts.model(old).getGraph().getNodeCount();
            click("Load example in a new workspace");Workspace example=pc.getCurrentWorkspace();GephiFacts f=GephiFacts.inspect(example);
            if(!(f.nodes()==77&&f.edges()==254&&f.direction().equals("undirected"))){
                Files.writeString(out.resolve("example-debug.txt"),pc.getAllProjects().stream().flatMap(pj->pj.getWorkspaces().stream()).map(ws0->GephiFacts.inspect(ws0).toString()).reduce("",(a,b)->a+"\n"+b)+"\nCURRENT: "+f.toString()+"\n"+edt(()->{StringBuilder s=new StringBuilder("step="+session().step()+" busy="+busy()+" ops="+session().operations()+"\n");for(Component c:components(panel))if(c instanceof JTextArea t)s.append(t.getText()).append("\n");return s.toString();}));
            }
            ok(f.nodes()==77&&f.edges()==254&&f.direction().equals("undirected"),"offline example verified in real Gephi graph");ok(old==null||old!=example&&GephiFacts.model(old).getGraph().getNodeCount()==oldNodes,"example preserves prior workspace");ok(!session().semantics.isBlank(),"example semantics are retained without asking twice");
            // Known semantics take us straight to the supported menu.
            if(session().step().equals("understand"))click("Recommended guided exploration");else click("Arrange the elements");
            click("Try this arrangement");ok(session().step().equals("sizes"),"requested ForceAtlas2 completed and advanced only once");
            ok(!offered("Count links coming in") && !offered("Count links going out"), "no arrow choices on Les Misérables");
            panelShot(panel,"panel-sizes.png");
            click("Count all links");ok(session().step().equals("communities"),"degree size action verified");
            ok(status().contains("Valjean") && status().contains("36"), "measured leader appears in the dock");
            ok(!session().details.toString().contains("Valjean"), "the name stays out of the action record");
            ok(!offered("Use existing groups"), "no empty reuse option");
            panelShot(panel,"panel-observation.png");
            click("Find and color the groups");ok(session().step().equals("readability"),"bounded modularity + category colors verified");
            click("Show names");ok(session().step().equals("readResult"),"Overview and Preview labels verified");
            screenshot("desktop-result.png");panelShot(panel,"panel-result.png");
            f=GephiFacts.inspect(example);GephiActions.execute("exportSvg",f,new CancellationToken(),x->{},out.resolve("example.svg"),false);GephiActions.execute("exportPng",f,new CancellationToken(),x->{},out.resolve("example.png"),false);
            ok(Files.size(out.resolve("example.svg"))>100&&ImageIO.read(out.resolve("example.png").toFile())!=null,"real valid SVG and PNG exported");
            try{GephiActions.execute("exportSvg",f,new CancellationToken(),x->{},out.resolve("example.svg"),false);throw new AssertionError("overwrite bypassed");}catch(IllegalStateException expected){ok(true,"export overwrite rejected without approval");}
            // Back changes cards, not graph styling, and cannot replay a completed action.
            click("Back");ok(session().step().equals("readability")&&session().operations().get("labels").equals("completed"),"Back does not undo or replay labels");
            // Narrow native Swing rendering, no browser/mock.
            FirstStepsPanel narrow=edt(()->new FirstStepsPanel());JFrame frame=edt(()->{JFrame x=new JFrame(FirstStepsPanel.NAME);x.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);x.add(narrow);x.setBounds(20,20,320,850);x.setVisible(true);return x;});Thread.sleep(1200);screenshot("desktop-narrow.png");panelShot(narrow,"panel-narrow-en.png");/* Other locales are tested in separate native Gephi launches by run-i18n-qa.sh. */edt(()->{narrow.close();frame.dispose();return null;});
            // Filters retain totals; stale workspace facts never mutate another workspace.
            GraphModel em=GephiFacts.model(example);GraphView view=em.createView(n->n.getId().equals("Valjean"),e->false);em.setVisibleView(view);f=GephiFacts.inspect(example);ok(f.filtered()&&f.nodes()==77&&f.visibleNodes()==1,"filtered visible/total counts are distinguished");em.setVisibleView(em.getGraph().getView());em.destroyView(view);
            Workspace target=edt(()->{Workspace x=pc.newWorkspace(pc.getCurrentProject());pc.openWorkspace(x);return x;});idle();
            try{GephiActions.execute("degree",GephiFacts.inspect(example),new CancellationToken(),x->{},null,false);throw new AssertionError("stale action accepted");}catch(IllegalStateException expected){ok(true,"stale workspace action refused before mutation");}
            GraphModel tm=GephiFacts.model(target);Node single=tm.factory().newNode("single");tm.getGraph().addNode(single);GephiActions.execute("layout",GephiFacts.inspect(target),new CancellationToken(),x->{},null,false);ok(single.x()==0&&single.y()==0,"single-node/edgeless layout is bounded and finite");
            CancellationToken cancel=new CancellationToken();cancel.cancel();try{GephiActions.execute("degree",GephiFacts.inspect(target),cancel,x->{},null,false);throw new AssertionError("cancel accepted");}catch(RuntimeException expected){ok(true,"cancelled action not reported successful");}
            // Journey C4 is a real native manual UI operation, not graph generation by the assistant.
            start();click("I don’t have a network yet: help me create one.");click("A few people and relationships");click("Create an empty new workspace");
            ok(pc.getCurrentWorkspace() != target && GephiFacts.inspect(pc.getCurrentWorkspace()).nodes() == 0,
                    "manual workspace starts empty even after editing the old network");
            click("Check my progress");ok(session().step().equals("manual"),"manual check with no nodes stays recoverable");
            addNativeNode("Alice");
            for (int i = 0; i < 50 && GephiFacts.inspect(pc.getCurrentWorkspace()).nodes() != 1; i++) Thread.sleep(100);
            click("Recheck");
            ok(session().step().equals("manual") && status().equals(I18n.text("ui.manual.second")),
                    "one person needs a second, step=" + session().step() + " nodes=" +
                    GephiFacts.inspect(pc.getCurrentWorkspace()).visibleNodes() + " status=" + status());
            addNativeNode("Bob");ok(GephiFacts.inspect(pc.getCurrentWorkspace()).nodes()==2,"native Add node dialogs accept Labels and assign IDs");click("Check my progress");ok(session().step().equals("manual"),"manual check with missing edge explains omission");addNativeEdge();click("Check my progress");ok(session().step().equals("understand"),"native manual nodes/edge creation joins exploration");
            // Native Journey B cancellation keeps the old graph, and cannot be mistaken for an import result.
            start();click("I have a network: help me open it in Gephi.");
            chooseFileLater();JDialog selectedChooser=fileChooser();edt(()->{for(Component component:components(selectedChooser))if(component instanceof JFileChooser chooser){chooser.cancelSelection();return null;}throw new AssertionError("native file chooser missing");});idle();click("Report read — check the network");ok(session().step().equals("importCheck"),"cancelled native file chooser does not advance on unchanged old graph");
            importCsvGui("scripts/qa/fixtures/tiny.csv", 2, 1);
            click("Choose a step");click("Highlight the most linked");click("Count all links");
            ok(status().equals(I18n.text("ui.count.equal", I18n.text("ui.count.degree"), 1)),
                    "equal counts explain equal size and ignore weight");
            importCsvGui("docs/messages.csv", 3, 2);
            ok(GephiFacts.inspect(pc.getCurrentWorkspace()).direction().equals("directed"), "CSV keeps arrows");
            click("Choose a step");click("Highlight the most linked");click("Count links coming in");
            ok(status().contains("Bob") && status().contains("2"), "CSV recipient Bob has two incoming links, status=" + status());
            click("Back");click("Count links going out");
            ok(status().equals(I18n.text("ui.count.tie", I18n.text("ui.count.outDegree"), 1, 2)),
                    "CSV senders share the highest outgoing count");
            GraphModel messages = GephiFacts.model(pc.getCurrentWorkspace());
            ok(messages.getGraph().getNode("Alice").size() == messages.getGraph().getNode("Cara").size()
                    && messages.getGraph().getNode("Alice").size() > messages.getGraph().getNode("Bob").size(),
                    "CSV drawing agrees with the prediction");
            ok(GephiFacts.inspect(pc.getCurrentWorkspace()).labels()
                    == (messages.getGraph().getNode("Alice").getLabel() != null && !messages.getGraph().getNode("Alice").getLabel().isBlank()),"names match the CSV importer, labels=" + GephiFacts.inspect(pc.getCurrentWorkspace()).labels());
            // Installed native file importers, including spreadsheet CSV and VOSviewer-compatible GML.
            ImportController ic=Lookup.getDefault().lookup(ImportController.class);
            Path fixture=Path.of("scripts/qa/fixtures");
            for(String filename:List.of("tiny.gexf","tiny.graphml","tiny.csv","vosviewer-network.gml")){
                org.gephi.io.importer.api.Container container=ic.importFile(fixture.resolve(filename).toFile());ok(container!=null&&container.verify(),"native importer validates "+filename);
                ok(container.getUnloader().getNodeCount()==2&&container.getUnloader().getEdgeCount()==1,"native importer actual counts: "+filename);
                Workspace ws=edt(()->{Workspace x=pc.newWorkspace(pc.getCurrentProject());pc.openWorkspace(x);return x;});Processor processor=Lookup.getDefault().lookupAll(Processor.class).stream().filter(x->x.getClass().getSimpleName().equals("DefaultProcessor")).findFirst().orElseThrow();ic.process(container,processor,ws);ok(GephiFacts.inspect(ws).nodes()==2&&GephiFacts.inspect(ws).edges()==1,"native import committed: "+filename);
                if(filename.equals("tiny.gexf")){
                    GephiFacts d=GephiFacts.inspect(ws);ok(d.direction().equals("directed"),"directed graph inspection");GephiActions.execute("inDegree",d,new CancellationToken(),x->{},null,false);ok(true,"incoming degree preset on directed graph");
                }
            }
            // Project file round-trip through native API; original project retained by Gephi.
            Path project=out.resolve("roundtrip.gephi");Project original=pc.getCurrentProject();pc.saveProject(original,project.toFile());ok(Files.size(project)>0,"native project saved");Project opened=pc.openProject(project.toFile());ok(opened!=null&&opened.getWorkspaces().size()>=1,"native project reopened");
            // Complete plugin client -> real local Java server -> FAKE provider, not paid JEV.
            var response=IntentClient.resolve("http://127.0.0.1:19065/v1/intent",Workflow.load(),"start","fr","Mon réseau est déjà ouvert");ok(response.status().equals("OK")&&response.intent().equals("explore"),"actual plugin client / local service / fake provider integration");
            edt(()->{top.close();return null;});
            Files.write(out.resolve("desktop-report.txt"),report);Files.writeString(out.resolve("done"),"PASS\n");
        }catch(Throwable error){Files.write(out.resolve("desktop-report.txt"),report);throw error;}
    }
}
