package org.gephi.plugins.aiassistant.tool.handlers;

import java.lang.reflect.Method;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.gephi.visualization.api.VisualizationController;
import org.openide.util.Lookup;

/** Renderer pause pattern adapted from Matt Artz's Apache-2.0 gephi-ai plugin. */
final class RendererGuard implements AutoCloseable {
    private static final Logger LOG=Logger.getLogger(RendererGuard.class.getName());private static final Object GATE=new Object();private static int depth;private static Object engine;
    static RendererGuard pause(){synchronized(GATE){depth++;if(depth==1){engine=engine();if(engine!=null)try{engine.getClass().getMethod("pauseUpdating").invoke(engine);}catch(Throwable e){LOG.log(Level.FINE,"Renderer pause unavailable",e);engine=null;}}}return new RendererGuard();}
    private static Object engine(){try{VisualizationController c=Lookup.getDefault().lookup(VisualizationController.class);if(c==null)return null;Method m=c.getClass().getMethod("getEngine");Object r=m.invoke(c);return r instanceof Optional<?> o?o.orElse(null):r;}catch(Throwable e){return null;}}
    @Override public void close(){synchronized(GATE){if(depth==0)return;depth--;if(depth==0&&engine!=null)try{engine.getClass().getMethod("resumeUpdating").invoke(engine);}catch(Throwable e){LOG.log(Level.FINE,"Renderer resume failed",e);}finally{engine=null;}}}
}
