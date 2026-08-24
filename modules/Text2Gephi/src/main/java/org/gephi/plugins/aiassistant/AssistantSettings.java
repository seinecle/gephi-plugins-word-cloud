package org.gephi.plugins.aiassistant;

import java.net.URI;
import java.time.Duration;
import java.util.prefs.Preferences;
import org.gephi.plugins.aiassistant.agent.ResponseVerbosity;
import org.gephi.plugins.aiassistant.provider.ProviderConfiguration;
import org.gephi.plugins.aiassistant.provider.ReasoningEffort;
import org.openide.util.NbPreferences;

public final class AssistantSettings {
    private final Preferences p=NbPreferences.forModule(AssistantSettings.class);
    public ProviderConfiguration.Kind provider(){try{return ProviderConfiguration.Kind.valueOf(p.get("provider","OPENAI"));}catch(Exception e){return ProviderConfiguration.Kind.OPENAI;}}
    public void provider(ProviderConfiguration.Kind v){p.put("provider",v.name());}
    public String model(){return p.get("model",provider()==ProviderConfiguration.Kind.ANTHROPIC?"claude-sonnet-4-5":"gpt-5-mini");}public void model(String v){p.put("model",v);}
    public URI baseUri(){String fallback=switch(provider()){case OPENAI->"https://api.openai.com/v1/";case ANTHROPIC->"https://api.anthropic.com/v1/";case OPENAI_COMPATIBLE->"http://127.0.0.1:11434/v1/";};return URI.create(p.get("baseUri",fallback));}public void baseUri(String v){p.put("baseUri",v);}
    public String organization(){return p.get("organization","");}public void organization(String v){p.put("organization",v==null?"":v.strip());}
    public String project(){return p.get("project","");}public void project(String v){p.put("project",v==null?"":v.strip());}
    public int timeoutSeconds(){return Math.max(5,Math.min(600,p.getInt("timeoutSeconds",120)));}public void timeoutSeconds(int v){p.putInt("timeoutSeconds",v);}
    public int maxCycles(){return Math.max(1,Math.min(50,p.getInt("maxCycles",12)));}public void maxCycles(int v){p.putInt("maxCycles",v);}
    public int maxSampleNodes(){return Math.max(0,Math.min(500,p.getInt("maxSampleNodes",20)));}public void maxSampleNodes(int v){p.putInt("maxSampleNodes",v);}
    public int maxSampleEdges(){return Math.max(0,Math.min(1000,p.getInt("maxSampleEdges",20)));}public void maxSampleEdges(int v){p.putInt("maxSampleEdges",v);}
    public int maxResultCharacters(){return Math.max(1000,Math.min(200000,p.getInt("maxResultCharacters",24000)));}public void maxResultCharacters(int v){p.putInt("maxResultCharacters",v);}
    public boolean autoSnapshot(){return p.getBoolean("autoSnapshot",true);}public void autoSnapshot(boolean v){p.putBoolean("autoSnapshot",v);}
    public long snapshotElementLimit(){return Math.max(1000,p.getLong("snapshotElementLimit",500000));}public void snapshotElementLimit(long v){p.putLong("snapshotElementLimit",v);}
    public boolean mcpEnabled(){return p.getBoolean("mcpEnabled",false);}public void mcpEnabled(boolean v){p.putBoolean("mcpEnabled",v);}
    public int mcpPort(){return Math.max(1024,Math.min(65535,p.getInt("mcpPort",8765)));}public void mcpPort(int v){p.putInt("mcpPort",v);}
    public boolean externalConfirmations(){return p.getBoolean("externalConfirmations",true);}public void externalConfirmations(boolean v){p.putBoolean("externalConfirmations",v);}
    public boolean debug(){return p.getBoolean("debug",false);}public void debug(boolean v){p.putBoolean("debug",v);}
    public ResponseVerbosity responseVerbosity(){try{return ResponseVerbosity.valueOf(p.get("responseVerbosity","DEFAULT"));}catch(Exception e){return ResponseVerbosity.DEFAULT;}}public void responseVerbosity(ResponseVerbosity v){p.put("responseVerbosity",v.name());}
    public ReasoningEffort reasoningEffort(){try{return ReasoningEffort.valueOf(p.get("reasoningEffort","LOW"));}catch(Exception e){return ReasoningEffort.LOW;}}public void reasoningEffort(ReasoningEffort v){p.put("reasoningEffort",v.name());}
    public boolean onboardingComplete(){return p.getBoolean("onboardingComplete",false);}public void onboardingComplete(boolean v){p.putBoolean("onboardingComplete",v);}
    public String secretId(){return provider().name().toLowerCase()+"."+Integer.toHexString(baseUri().normalize().toString().hashCode());}
}
