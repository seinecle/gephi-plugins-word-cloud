package org.gephi.firststeps;

import java.util.*;

/** Navigation is not undo. Completed operations are not replayed by Back or restoration. */
public final class Session {
    private String step;
    private long revision;
    private final Deque<String> history = new ArrayDeque<>();
    private final Map<String,String> operations = new LinkedHashMap<>();
    private boolean running;
    public final Map<String,String> details=new LinkedHashMap<>();
    public String semantics = "";
    public String handoff = "";
    public String importOrigin = "";
    public Session(String start) { step=start; }
    public String step() { return step; }
    public long revision() { return revision; }
    public boolean running() { return running; }
    public Map<String,String> operations() { return Collections.unmodifiableMap(new LinkedHashMap<>(operations)); }
    public void go(String id) { if (running) throw new IllegalStateException("Operation running"); history.push(step); step=id; revision++; }
    public void back() { if (!running && !history.isEmpty()) { step=history.pop(); revision++; } }
    public boolean begin(String action) {
        if (running || "completed".equals(operations.get(action))) return false;
        running=true; operations.put(action,"running"); revision++; return true;
    }
    public void end(String action, String status) { operations.put(action,status); running=false; revision++; }
    public void rememberDetail(String action,String detail) { if(Workflow.ACTIONS.contains(action)&&detail!=null)details.put(action,detail.substring(0,Math.min(512,detail.length()))); }
    public void skip(String step) { operations.put("step:"+step,"skipped"); revision++; }
    public void allowRepeat(String action) { if(running)throw new IllegalStateException("Operation running"); operations.remove(action); revision++; }
    public void restoreOperation(String action,String status) {
        if ((Workflow.ACTIONS.contains(action)||action.startsWith("step:")) && Set.of("completed","skipped","failed","cancelled","running").contains(status))
            operations.put(action,status.equals("running")?"interrupted":status);
    }
    public void invalidate() { revision++; }
    public void restore(String verifiedStep) { step=verifiedStep; history.clear(); revision++; }
}
