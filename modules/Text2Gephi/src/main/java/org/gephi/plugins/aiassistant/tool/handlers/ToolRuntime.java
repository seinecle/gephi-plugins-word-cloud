package org.gephi.plugins.aiassistant.tool.handlers;

import org.gephi.plugins.aiassistant.safety.OutputLimiter;
import org.gephi.plugins.aiassistant.safety.UndoService;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;

public final class ToolRuntime implements AutoCloseable {
    private final ToolRegistry registry;private final LayoutTools layouts=new LayoutTools();
    public ToolRuntime(int maximumResultCharacters,UndoService undo){registry=new ToolRegistry(new OutputLimiter(maximumResultCharacters));new InspectionTools().register(registry);new ProjectWorkspaceTools(undo).register(registry);new GraphMutationTools().register(registry);layouts.register(registry);new StatisticsTools().register(registry);new AppearanceTools().register(registry);new FilterSelectionTools().register(registry);new PreviewIoTools().register(registry);}
    public ToolRegistry registry(){return registry;}
    @Override public void close(){layouts.close();}
}
