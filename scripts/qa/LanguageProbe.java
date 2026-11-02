package qa;
import java.lang.instrument.Instrumentation;
import java.net.*;
import java.nio.file.*;

/** Isolated native-language desktop QA; never shipped. */
public final class LanguageProbe {
    public static void premain(String args,Instrumentation instrumentation){
        Thread t=new Thread(()->{try{
            ClassLoader module=null;
            for(int i=0;i<90&&module==null;i++){
                for(Class<?> c:instrumentation.getAllLoadedClasses())if(c.getName().equals("org.gephi.plugins.aiassistant.Installer")){module=c.getClassLoader();break;}
                if(module==null)Thread.sleep(1000);
            }
            if(module==null)throw new IllegalStateException("PLUGIN_NOT_LOADED");
            Thread.sleep(8000);
            new URLClassLoader(new URL[]{Path.of(args).toUri().toURL()},module).loadClass("qa.LanguageScenario").getMethod("run").invoke(null);
        }catch(Throwable e){try{
            Path out=Path.of(System.getProperty("i18n.qa.output"));Files.createDirectories(out);
            java.io.StringWriter w=new java.io.StringWriter();e.printStackTrace(new java.io.PrintWriter(w));Files.writeString(out.resolve("error.txt"),w.toString());
        }catch(Exception ignored){}}},"native-language-probe");t.setDaemon(true);t.start();
    }
}
