package org.gephi.plugins.aiassistant.provider;

import org.gephi.plugins.aiassistant.provider.anthropic.AnthropicProvider;
import org.gephi.plugins.aiassistant.provider.compatible.OpenAICompatibleProvider;
import org.gephi.plugins.aiassistant.provider.openai.OpenAIProvider;

public final class ProviderFactory {
    private ProviderFactory() { }
    public static ModelProvider create(ProviderConfiguration c){return switch(c.kind()){case OPENAI->new OpenAIProvider(c);case ANTHROPIC->new AnthropicProvider(c);case OPENAI_COMPATIBLE->new OpenAICompatibleProvider(c);};}
}
