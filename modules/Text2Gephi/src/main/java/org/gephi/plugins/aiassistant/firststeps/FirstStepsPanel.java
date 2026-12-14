package org.gephi.plugins.aiassistant.firststeps;

import com.google.gson.*;
import java.awt.*;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.prefs.Preferences;
import javax.swing.*;
import javax.swing.event.*;
import org.gephi.firststeps.*;
import org.gephi.plugins.aiassistant.provider.CancellationToken;
import org.gephi.project.api.*;
import org.openide.awt.Actions;
import org.openide.util.Lookup;

/** Native guided workspace. No legacy AgentEngine/provider or MCP is started here. */
public final class FirstStepsPanel extends JPanel implements AutoCloseable {
    private static final long serialVersionUID = 1L;
    public static final String NAME="Gephi assistant for your first steps";
    private final Workflow workflow=I18n.workflow();private final ResourceCatalog catalog=ResourceCatalog.load(workflow);
    private final Preferences settings=Preferences.userRoot().node("org/gephi/plugins/text2gephi/firststeps");
    private final Map<String,Session> sessions=new HashMap<>();
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"firststeps-local");t.setDaemon(true);return t;});
    private static final class ScrollCard extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        public Dimension getPreferredScrollableViewportSize(){return new Dimension(340,450);}
        public int getScrollableUnitIncrement(Rectangle r,int o,int d){return 20;}
        public int getScrollableBlockIncrement(Rectangle r,int o,int d){return 150;}
        public boolean getScrollableTracksViewportWidth(){return true;}
        public boolean getScrollableTracksViewportHeight(){return false;}
    }
    private final ExecutorService intents=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"firststeps-intent");t.setDaemon(true);return t;});
    private final FirstStepsStyle style=new FirstStepsStyle();
    private final JPanel card=new ScrollCard(),choices=new JPanel();
    private final JTextArea objective=area(),explanation=area(),factsText=area(),record=area(),draft=new JTextArea(3,15);
    private final JTextArea status=area(),privacy=area(),counter=area();
    private final JButton submit=new JButton(),stop=new JButton(),back=new JButton(),help=new JButton(),start=new JButton(),check=new JButton();
    private JScrollPane storyScroll;private String lastRenderedStep="";
    private final JPanel optionalText=new JPanel();private final JToggleButton optional=new JToggleButton();
    private final List<String> history=new ArrayList<>();
    private Session session;private GephiFacts facts=GephiFacts.inspect(null);
    private CancellationToken cancellation=new CancellationToken();private volatile boolean busy;private boolean intentBusy,expectWorkspace,closed;
    private long taskSequence;private final String locale=I18n.language();private String serviceUrl;private String lastCheckpoint="";
    private final WorkspaceListener listener=new WorkspaceListener(){
        public void initialize(Workspace w){}public void unselect(Workspace w){}public void close(Workspace w){}
        public void select(Workspace w){SwingUtilities.invokeLater(()->workspaceChanged());}
        public void disable(){SwingUtilities.invokeLater(()->workspaceChanged());}
    };
    private static JTextArea area(){return new FirstStepsStyle.WrappingText();}
    public FirstStepsPanel(){
        super(new BorderLayout());serviceUrl=settings.get("serviceUrl",IntentClient.DEFAULT_ENDPOINT);
        setBackground(style.surface);
        JPanel header=new JPanel(new BorderLayout(12,0));header.setBackground(style.surface);
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,0,1,0,style.line),BorderFactory.createEmptyBorder(14,16,14,12)));
        JTextArea name=area();name.setText(NAME);name.setFocusable(false);style.text(name,13,true,style.ink);
        JButton config=new JButton(style.settingsIcon());style.button(config,false);config.setToolTipText(msg("ui.settings"));
        config.getAccessibleContext().setAccessibleName(msg("ui.settings"));header.add(name,BorderLayout.CENTER);header.add(config,BorderLayout.EAST);add(header,BorderLayout.NORTH);
        card.setLayout(new BoxLayout(card,BoxLayout.Y_AXIS));card.setBackground(style.surface);card.setBorder(BorderFactory.createEmptyBorder(20,16,20,16));
        style.text(objective,22,true,style.ink);objective.setBorder(BorderFactory.createEmptyBorder(0,0,10,0));
        style.text(explanation,14,false,style.ink);explanation.setBorder(BorderFactory.createEmptyBorder(0,0,18,0));
        style.text(factsText,12,false,style.muted);factsText.setOpaque(true);factsText.setBackground(style.context);
        factsText.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0,2,0,0,style.line),BorderFactory.createEmptyBorder(10,12,10,10)));
        style.text(record,13,false,style.ink);record.setBorder(BorderFactory.createEmptyBorder(0,0,16,0));
        card.add(objective);card.add(explanation);card.add(factsText);card.add(Box.createVerticalStrut(18));card.add(record);
        choices.setOpaque(false);choices.setLayout(new BoxLayout(choices,BoxLayout.Y_AXIS));choices.setAlignmentX(LEFT_ALIGNMENT);card.add(choices);
        JScrollPane scroll=new JScrollPane(card);storyScroll=scroll;scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());scroll.getViewport().setBackground(style.surface);scroll.getVerticalScrollBar().setUnitIncrement(20);add(scroll,BorderLayout.CENTER);
        scroll.getViewport().addComponentListener(new java.awt.event.ComponentAdapter(){@Override public void componentResized(java.awt.event.ComponentEvent e){choices.invalidate();optionalText.invalidate();card.revalidate();}});
        JPanel bottom=new JPanel();bottom.setLayout(new BoxLayout(bottom,BoxLayout.Y_AXIS));bottom.setBackground(style.surface);
        bottom.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,style.line),BorderFactory.createEmptyBorder(12,12,12,12)));
        JPanel nav=new JPanel(new GridLayout(0,2,6,6));nav.setOpaque(false);
        JButton historyButton=new JButton(msg("ui.history"));
        for(JButton b:List.of(back,help,start,check,stop,historyButton)){style.button(b,false);nav.add(b);}
        nav.setAlignmentX(LEFT_ALIGNMENT);nav.setMaximumSize(new Dimension(Integer.MAX_VALUE,nav.getPreferredSize().height));bottom.add(nav);bottom.add(Box.createVerticalStrut(8));
        optionalText.setOpaque(false);optionalText.setAlignmentX(LEFT_ALIGNMENT);optionalText.setLayout(new BoxLayout(optionalText,BoxLayout.Y_AXIS));
        optionalText.setBorder(BorderFactory.createEmptyBorder(16,0,0,0));
        style.text(privacy,13,false,style.muted);privacy.setText(msg("ui.privacy.initial"));privacy.setBorder(BorderFactory.createEmptyBorder(0,0,8,0));optionalText.add(privacy);
        draft.setFont(style.body);draft.setForeground(style.ink);draft.setBackground(style.surface);draft.setCaretColor(style.accent);
        draft.setLineWrap(true);draft.setWrapStyleWord(true);draft.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));draft.getAccessibleContext().setAccessibleName(msg("ui.draft.accessible"));
        JScrollPane draftScroll=new JScrollPane(draft);draftScroll.setBorder(BorderFactory.createLineBorder(style.line));draftScroll.setAlignmentX(LEFT_ALIGNMENT);
        draft.addFocusListener(new java.awt.event.FocusAdapter(){
            @Override public void focusGained(java.awt.event.FocusEvent e){draftScroll.setBorder(BorderFactory.createLineBorder(style.accent));}
            @Override public void focusLost(java.awt.event.FocusEvent e){draftScroll.setBorder(BorderFactory.createLineBorder(style.line));}
        });
        draftScroll.setMinimumSize(new Dimension(0,92));draftScroll.setPreferredSize(new Dimension(200,92));draftScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE,92));optionalText.add(draftScroll);optionalText.add(Box.createVerticalStrut(8));
        style.text(counter,12,false,style.muted);counter.setBorder(BorderFactory.createEmptyBorder(0,0,8,0));optionalText.add(counter);
        JPanel send=new JPanel(new BorderLayout(8,0)){
            @Override public Dimension getMaximumSize(){return new Dimension(Integer.MAX_VALUE,getPreferredSize().height);}
        };send.setOpaque(false);style.button(submit,true);
        send.add(submit,BorderLayout.EAST);send.setAlignmentX(LEFT_ALIGNMENT);optionalText.add(send);
        optionalText.setVisible(false);card.add(optionalText);
        style.button(optional,false);optional.setForeground(style.accent);optional.setMaximumSize(new Dimension(Integer.MAX_VALUE,38));optional.setAlignmentX(LEFT_ALIGNMENT);bottom.add(optional);
        style.text(status,12,false,style.muted);status.setBorder(BorderFactory.createEmptyBorder(8,2,0,2));bottom.add(status);
        optional.addActionListener(e->{optionalText.setVisible(optional.isSelected());revalidate();if(optional.isSelected())SwingUtilities.invokeLater(()->{optionalText.scrollRectToVisible(new Rectangle(0,0,optionalText.getWidth(),optionalText.getHeight()));draft.requestFocusInWindow();});});add(bottom,BorderLayout.SOUTH);
        draft.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){count();}public void removeUpdate(DocumentEvent e){count();}public void changedUpdate(DocumentEvent e){count();}});
        config.addActionListener(e->configure());
        back.addActionListener(e->goBack());help.addActionListener(e->showHelp());start.addActionListener(e->navigate("start"));
        stop.addActionListener(e->{cancellation.cancel();status.setText(msg("ui.stopping"));});check.addActionListener(e->runInspection(session.step().equals("manual") ? "understand" : null));
        historyButton.addActionListener(e->{JTextArea a=area();a.setText(String.join("\n",history));a.setColumns(38);a.setRows(16);JOptionPane.showMessageDialog(this,new JScrollPane(a),msg("ui.history.title"),JOptionPane.INFORMATION_MESSAGE);});
        submit.addActionListener(e->interpret());
        ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);if(pc!=null)pc.addWorkspaceListener(listener);
        workspaceChanged();
    }
    private String msg(String key,Object... args){return I18n.text(key,args);}
    private String key(Workspace w){return w==null?"no-workspace":w.getProject().getUniqueIdentifier()+":"+w.getId();}
    private String storageKey(String key){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
    private void workspaceChanged(){
        if(closed||expectWorkspace)return;
        cancellation.cancel();
        // Inspect the newly selected workspace even when the previous worker is still unwinding.
        taskSequence++;
        busy = false;
        Workspace w=GephiFacts.current();String k=key(w);
        String previousStep=session==null?null:session.step();String previousHandoff=session==null?"":session.handoff;String previousImport=session==null?"":session.importOrigin;
        session=sessions.computeIfAbsent(k,x->new Session(workflow.start()));
        if("importCheck".equals(previousStep)){session.restore("importCheck");session.handoff=previousHandoff;session.importOrigin=previousImport;}
        String raw=settings.get("checkpoint."+storageKey(k),"");
        lastCheckpoint = session.step().equals(workflow.start()) ? raw : "";
        facts = GephiFacts.inspect(null);
        runInspection(null);
    }
    private void goBack() {
        if (busy) return;
        session.back();
        status.setText("");
        save();
        render();
    }

    private void save(){
        if (sessions.get(key(GephiFacts.current())) != session) return;
        JsonObject o=new JsonObject();o.addProperty("version",workflow.version());o.addProperty("step",session.step());o.addProperty("handoff",session.handoff);o.addProperty("importOrigin",session.importOrigin);o.addProperty("semantics",session.semantics.substring(0,Math.min(1024,session.semantics.length())));o.add("operations",new Gson().toJsonTree(session.operations()));o.add("details",new Gson().toJsonTree(session.details));
        settings.put("checkpoint."+storageKey(key(GephiFacts.current())),o.toString());
    }
    private void navigate(String target){if(busy)return;lastCheckpoint="";status.setText("");workflow.step(target);session.go(target);history.add(workflow.step(target).copy(locale).title());if(history.size()>100)history.remove(0);save();render();}
    private void render(){
        Workflow.Step step=workflow.step(session.step());objective.setText(step.copy(locale).title());explanation.setText(GuideChoices.explanation(step, facts, locale));
        if(step.id().equals("empty")&&facts.nodes()>0&&!facts.usable())explanation.setText(msg("ui.filtered.explanation"));
        if(step.id().equals("understand")&&!session.semantics.isBlank())explanation.setText(msg("ui.semantics.known"));
        if(!session.handoff.isBlank()&&step.id().equals("handoff"))explanation.append("\n\n"+resourceText(session.handoff));
        String context = summary();
        if (step.id().equals("understand") && !session.semantics.isBlank()) context += "\n" + session.semantics;
        factsText.setText(context);
        record.setText(step.id().equals("readResult")||step.id().equals("finish")?operationRecord():"");
        record.setVisible(!record.getText().isBlank());
        choices.removeAll();
        if(!lastCheckpoint.isBlank()&&step.id().equals("start")){button(msg("ui.resume"),()->resume(),choices);}
        if(step.id().equals("understand")&&session.semantics.isBlank())button(msg("ui.semantics.describe"),()->semantics(),choices);
        for (Workflow.Choice c : GuideChoices.available(step, facts)) {
            JButton b=button(c.label(locale),()->choose(step.id(),c.id()),choices);b.setEnabled(!busy);
            if(c.action()!=null&&isMutation(c.action())&&"completed".equals(session.operations().get(c.action()))) {
                ((JTextArea)b.getClientProperty("wrappedLabel")).setText(c.label(locale)+msg("ui.completed.suffix"));
                button(msg("ui.continue"),()->navigate(c.target()),choices);
                button(msg("ui.repeat"), () -> choose(step.id(), c.id(), true), choices);
                b.setEnabled(false);
            }
        }
        for(Component component:choices.getComponents())if(component instanceof JButton b)b.setEnabled(b.isEnabled()&&!busy);
        back.setText(msg("ui.back"));back.setToolTipText(msg("ui.back.tooltip"));help.setText(msg("ui.help"));optional.setText(msg("ui.optional"));optional.setToolTipText(msg("ui.optional.tooltip"));privacy.setText(msg(serviceUrl.isBlank()?"ui.text.offline":"ui.privacy"));start.setText(msg("ui.changeGoal"));check.setText(msg("ui.recheck"));stop.setText(msg("ui.stop"));submit.setText(msg("ui.submit"));
        for(JButton b:List.of(back,help,start,check))b.setEnabled(!busy);stop.setEnabled(busy && session.running());count();card.revalidate();card.repaint();
        if(!lastRenderedStep.equals(step.id())){lastRenderedStep=step.id();SwingUtilities.invokeLater(()->storyScroll.getVerticalScrollBar().setValue(0));}
    }
    private JButton button(String text,Runnable task,JPanel parent){
        JButton b=style.choice(text,task);b.setEnabled(!busy);parent.add(b);parent.add(Box.createVerticalStrut(8));return b;
    }
    private String summary(){
        if(facts.workspace()==null)return msg("ui.workspace.none");
        String dir=switch(facts.direction()){case "directed"->msg("ui.directed");case "mixed"->msg("ui.mixed");default->msg("ui.undirected");};
        String counts = facts.workspace().getName() + "\n" + msg("ui.total.counts", facts.nodes(), facts.edges());
        if (facts.edges() > 0) counts += " — " + dir;
        if (facts.filtered()) {
            counts += "\n" + msg("ui.visible.counts", facts.visibleNodes(), facts.visibleEdges()) + msg("ui.filtered.suffix");
        }
        return counts;
    }
    private String operationRecord(){StringBuilder b=new StringBuilder(msg("ui.record"));session.operations().forEach((a,s)->{
            String name=a.startsWith("step:")?workflow.step(a.substring(5)).copy(locale).title():workflow.steps().stream().flatMap(x->x.choices().stream()).filter(c->a.equals(c.action())).map(c->c.label(locale)).findFirst().orElse(a);
            String state=switch(s){case "completed"->msg("ui.completed");case "skipped"->msg("ui.skipped");case "cancelled"->msg("ui.cancelled");case "failed"->msg("ui.failed");default->msg("ui.interrupted");};
            b.append(name).append(" — ").append(state);
            String detail=session.details.get(a);if(detail!=null&&s.equals("completed"))b.append(" · ").append(I18n.detail(a,detail));
            b.append("\n");
        });return b.toString();}
    private void count(){String error=TextLimits.error(draft.getText());counter.setForeground(error==null||error.equals("EMPTY_TEXT")?style.muted:style.accent);counter.setText(TextLimits.words(draft.getText())+msg("ui.wordCount")+(error==null||error.equals("EMPTY_TEXT")?"":error.equals("TEXT_BYTES_EXCEEDED")?msg("ui.bytesExceeded"):msg("ui.shorten")));submit.setEnabled(!serviceUrl.isBlank()&&!busy&&!intentBusy&&error==null);submit.setToolTipText(serviceUrl.isBlank()?msg("ui.text.offline"):null);}
    private void showHelp(){why();}
    private void why(){
        Workflow.Step step=workflow.step(session.step());
        List<String> options=GuideChoices.available(step, facts).stream().map(c->c.label(locale)+(c.action()!=null&&"completed".equals(session.operations().get(c.action()))?msg("ui.completed.suffix"):"")).toList();
        String network = session.semantics.isBlank() ? summary() : summary() + "\n" + session.semantics;
        new HelpPanel(step, locale, options, network, explanation.getText()).showDialog(this);
    }
    private void semantics(){JTextArea a=new JTextArea(session.semantics,4,25);a.setLineWrap(true);a.setWrapStyleWord(true);if(JOptionPane.showConfirmDialog(this,new JScrollPane(a),msg("ui.semantics.title"),JOptionPane.OK_CANCEL_OPTION)==JOptionPane.OK_OPTION){session.semantics=a.getText().substring(0,Math.min(1024,a.getText().length()));save();render();}}
    private void resume(){
        try{JsonObject o=JsonParser.parseString(lastCheckpoint).getAsJsonObject();if(!workflow.version().equals(o.get("version").getAsString()))throw new IllegalArgumentException();String id=o.get("step").getAsString();Workflow.Step step=workflow.step(id);
            if(!step.prerequisite().equals("none")&&!facts.usable())id="empty";
            session.restore(id);session.semantics=o.get("semantics").getAsString();session.handoff=o.get("handoff").getAsString();session.importOrigin=o.has("importOrigin")?o.get("importOrigin").getAsString():"";
            if(o.has("operations"))for(var e:o.getAsJsonObject("operations").entrySet())session.restoreOperation(e.getKey(),e.getValue().getAsString());
            if(o.has("details"))for(var e:o.getAsJsonObject("details").entrySet())session.rememberDetail(e.getKey(),e.getValue().getAsString());
            lastCheckpoint="";save();render();
        }catch(Exception e){lastCheckpoint="";navigate(facts.usable()?"understand":"start");}
    }
    private static boolean isMutation(String action){return !action.equals("inspect")&&!action.equals("import")&&!action.startsWith("resource:");}
    private void choose(String source,String choiceId){
        choose(source, choiceId, false);
    }

    private boolean allowed(Workflow.Choice choice, boolean repeat) {
        String reason = GuideChoices.blocked(choice.action(), facts);
        if (reason != null) {
            status.setText(I18n.error(reason));
            return false;
        }
        if (!repeat && choice.action() != null && "completed".equals(session.operations().get(choice.action()))) {
            status.setText(msg("ui.alreadyDone"));
            return false;
        }
        return true;
    }

    /** Modal Swing dialogs can process a workspace change before returning to us. */
    private boolean stillCurrent(Session owner, long revision, GephiFacts snapshot) {
        if (closed || busy || owner != session || revision != session.revision() || snapshot != facts) return false;
        if (!snapshot.unchanged()) {
            status.setText(I18n.error("GRAPH_CHANGED"));
            return false;
        }
        return true;
    }

    private void choose(String source, String choiceId, boolean repeat) {
        if (busy || closed || !source.equals(session.step())) return;
        Workflow.Choice c = workflow.choice(source, choiceId);
        if (!allowed(c, repeat)) return;
        if(c.action()==null){if(choiceId.equals("skip"))session.skip(source);if(source.equals("handoff")&&choiceId.equals("instructions")){
                String origin=session.handoff.equals("cowo")?"texts":session.handoff.equals("vosviewer")?"bibliographic":"table";
                JOptionPane.showMessageDialog(this,workflow.step(origin).copy(locale).text()+"\n\n"+resourceText(session.handoff),NAME,JOptionPane.INFORMATION_MESSAGE);return;}navigate(c.target());return;}
        String action=c.action();
        if(action.equals("inspect")){runInspection(c.target());return;}
        if(action.equals("import")){
            javax.swing.Action nativeOpen=Actions.forID("File","org.gephi.desktop.project.actions.OpenFile");
            if(nativeOpen==null||!nativeOpen.isEnabled()){status.setText(msg("ui.import.native"));return;}
            session.importOrigin=key(GephiFacts.current());navigate("importCheck");nativeOpen.actionPerformed(new java.awt.event.ActionEvent(this,0,"firststeps"));return;
        }
        if(action.startsWith("resource:")){handoff(action.substring(9));return;}
        Session owner = session;
        long revision = session.revision();
        GephiFacts snapshot = facts;
        Path path=null;boolean overwrite=false;
        if(action.startsWith("export")){
            JFileChooser fc=new JFileChooser();String ext=action.equals("exportSvg")?"svg":"png";fc.setSelectedFile(new java.io.File("network."+ext));fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(ext.toUpperCase(Locale.ROOT),ext));
            if(fc.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;path=fc.getSelectedFile().toPath();if(!path.toString().toLowerCase(Locale.ROOT).endsWith("."+ext))path=Path.of(path+"."+ext);
            if(Files.exists(path)){if(JOptionPane.showConfirmDialog(this,msg("ui.overwrite"),NAME,JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;overwrite=true;}
        }
        boolean creates = action.equals("example") || action.equals("newWorkspace");
        // A fresh workspace does not read or change the old graph. Manual edits there are harmless.
        if (creates ? !snapshot.matchesCurrent() : !stillCurrent(owner, revision, snapshot)) return;
        if (repeat) session.allowRepeat(action);
        if(!session.begin(action))return;long lease=++taskSequence;
        expectWorkspace=creates;busy=true;cancellation=new CancellationToken();CancellationToken token=cancellation;Workspace ws=snapshot.workspace();Path output=path;boolean replace=overwrite;status.setText(msg("ui.running"));render();
        CompletableFuture.supplyAsync(()->{try{
            GephiFacts current=GephiFacts.inspect(ws);if(!creates&&!current.matchesCurrent())throw new IllegalStateException("WORKSPACE_CHANGED");
            if(!creates&&(current.version()!=snapshot.version()||current.view()!=snapshot.view()))throw new IllegalStateException("GRAPH_CHANGED");
            return action.equals("example")?GephiActions.example(token):action.equals("newWorkspace")?GephiActions.createWorkspace(msg("ui.workspace.manual"),token):GephiActions.execute(action,current,token,p->SwingUtilities.invokeLater(()->{if(busy&&owner==session&&lease==taskSequence)status.setText(I18n.progress(p));}),output,replace);
        }catch(Exception e){throw new CompletionException(e);}},worker).whenComplete((result,error)->SwingUtilities.invokeLater(()->{
            if(closed)return;if(lease!=taskSequence){owner.end(action,"cancelled");return;}busy=false;expectWorkspace=false;boolean cancelled=token.isCancelled();boolean accepted=error==null&&!cancelled&&result.workspace()==GephiFacts.current();
            if (accepted) accepted = result.facts().unchanged();
            owner.end(action,accepted?"completed":cancelled?"cancelled":"failed");
            if(accepted){
                if(creates){session=sessions.computeIfAbsent(key(result.workspace()),x->new Session(workflow.start()));session.restoreOperation(action,"completed");if(action.equals("example"))session.semantics=msg("ui.semantics.example");}
                session.rememberDetail(action, result.detail());
                facts = result.facts();
                navigate(c.target());
                status.setText(result.observation().isBlank()
                        ? msg("ui.verified") + I18n.detail(action, result.detail()) : result.observation());
            } else {
                if (owner != session || !snapshot.matchesCurrent()) workspaceChanged();
                status.setText(msg("ui.failed.prefix") + safeError(error));
                save();
                render();
            }
        }));
    }
    private String safeError(Throwable error){if(error==null)return "";Throwable root=error;while(root.getCause()!=null)root=root.getCause();return I18n.error(root.getMessage()==null?"":root.getMessage());}
    private void runInspection(String target) {
        if (busy) return;
        long lease = ++taskSequence;
        busy = true;
        Workspace workspace = GephiFacts.current();
        Session owner = session;
        owner.invalidate();
        status.setText(msg("ui.inspecting"));
        render();
        CompletableFuture.supplyAsync(() -> GephiFacts.inspect(workspace), worker)
                .whenComplete((result, error) -> SwingUtilities.invokeLater(() -> {
                    if (closed || lease != taskSequence) return;
                    busy = false;
                    if (error != null) {
                        status.setText(msg("ui.inspection.failed"));
                    } else if (owner == session && workspace == GephiFacts.current()) {
                        facts = result;
                        afterInspection(target);
                    }
                    render();
                }));
    }

    private void afterInspection(String target) {
        status.setText(msg("ui.inspected"));
        String step = session.step();
        if (target == null) {
            if (!workflow.step(step).prerequisite().equals("none") && !facts.usable()) navigate("empty");
            return;
        }
        if ((step.equals("importCheck") || step.equals("csvHelp"))
                && (session.importOrigin.isBlank() || session.importOrigin.equals(key(facts.workspace())))) {
            status.setText(msg("ui.import.unverified"));
        } else if (step.equals("manual") && facts.filtered() && facts.visibleNodes() < facts.nodes()
                && facts.visibleNodes() < 2) {
            status.setText(msg("ui.manual.filtered"));
        } else if (step.equals("manual") && facts.visibleNodes() < 2) {
            status.setText(msg(facts.visibleNodes() == 0 ? "ui.manual.nodes" : "ui.manual.second"));
        } else if (step.equals("manual") && facts.visibleEdges() == 0) {
            status.setText(msg(facts.edges() > 0 ? "ui.manual.filtered" : "ui.manual.edges"));
        } else if (!facts.usable()) {
            navigate("empty");
        } else {
            navigate(!session.semantics.isBlank() && target.equals("understand") ? "menu" : target);
        }
    }

    private JsonObject resource(String id){return new Gson().toJsonTree(catalog.get(id)).getAsJsonObject();}
    private String resourceText(String id){JsonObject r=resource(id);return r.get("name").getAsString()+"\n"+r.get("url").getAsString()+"\n"+msg("ui.resource.caution");}
    private void handoff(String id){session.handoff=id;save();navigate("handoff");try{org.openide.awt.HtmlBrowser.URLDisplayer.getDefault().showURL(URI.create(resource(id).get("url").getAsString()).toURL());}catch(Exception e){status.setText(msg("ui.resource.open"));}}
    private void configure(){
        SettingsPanel panel=new SettingsPanel(serviceUrl,settings.get("configuredServiceUrl",IntentClient.DEFAULT_ENDPOINT));
        panel.showDialog(this,result->{
            if (!serviceUrl.equals(result.serviceUrl())) {
                session.invalidate();
                status.setText("");
            }
            serviceUrl=result.serviceUrl();settings.put("serviceUrl",serviceUrl);
            settings.put("configuredServiceUrl",result.rememberedUrl());render();
        });
    }
    private void interpret() {
        String text = draft.getText();
        if (serviceUrl.isBlank() || busy || intentBusy || TextLimits.error(text) != null) return;
        String endpoint = serviceUrl;
        String step = session.step();
        Session owner = session;
        long revision = session.revision();
        GephiFacts snapshot = facts;
        intentBusy = true;
        count();
        status.setText(msg("ui.interpreting"));
        CompletableFuture.supplyAsync(() -> {
            try {
                return IntentClient.resolve(endpoint, workflow, step, locale, text);
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, intents).whenComplete((response, error) -> SwingUtilities.invokeLater(() -> {
            if (closed) return;
            intentBusy = false;
            count();
            if (!stillCurrent(owner, revision, snapshot)) return;
            if (error != null || !"OK".equals(response.status())) {
                status.setText(msg(error == null && "DAILY_BUDGET_EXHAUSTED".equals(response.status())
                        ? "ui.budget.exhausted" : "ui.text.unavailable"));
                return;
            }
            status.setText("");
            switch (response.intent()) {
                case "HELP" -> why();
                case "START" -> navigate("start");
                case "BACK" -> goBack();
                case "NONE", "AMBIGUOUS", "OUT_OF_SCOPE" -> status.setText(msg("ui.noMatch"));
                default -> {
                    Workflow.Choice choice = workflow.choice(step, response.intent());
                    if (!allowed(choice, false)) return;
                    int answer = JOptionPane.showConfirmDialog(this, msg("ui.confirmIntent") + choice.label(locale),
                            NAME, JOptionPane.YES_NO_OPTION);
                    if (answer == JOptionPane.YES_OPTION && stillCurrent(owner, revision, snapshot)) {
                        choose(step, choice.id());
                    }
                }
            }
        }));
    }
    public void close(){closed=true;cancellation.cancel();ProjectController pc=Lookup.getDefault().lookup(ProjectController.class);if(pc!=null)pc.removeWorkspaceListener(listener);worker.shutdownNow();intents.shutdownNow();}
}
