package qa;
import java.lang.instrument.Instrumentation;
import java.net.*;
import java.nio.file.*;

/** Test-only Java agent, not included in either deliverable. */
public final class DesktopProbe {
    public static void premain(String args,Instrumentation instrumentation){
        Thread thread=new Thread(()->{
            try{
                ClassLoader module=null;
                for(int i=0;i<120&&module==null;i++){
                    for(Class<?> c:instrumentation.getAllLoadedClasses())if(c.getName().equals("org.gephi.plugins.aiassistant.Installer")){module=c.getClassLoader();break;}
                    if(module==null)Thread.sleep(1000);
                }
                if(module==null)throw new IllegalStateException("PLUGIN_INSTALLER_NOT_LOADED");
                Thread.sleep(8000);
                URLClassLoader loader=new URLClassLoader(new URL[]{Path.of(args).toUri().toURL()},module);
                loader.loadClass("qa.DesktopScenario").getMethod("run").invoke(null);
            }catch(Throwable error){try{java.io.StringWriter w=new java.io.StringWriter();error.printStackTrace(new java.io.PrintWriter(w));Files.writeString(Path.of("target/qa/desktop-error.txt"),w.toString());}catch(Exception ignored){}}
        },"desktop-probe");thread.setDaemon(true);thread.start();
    }
}
