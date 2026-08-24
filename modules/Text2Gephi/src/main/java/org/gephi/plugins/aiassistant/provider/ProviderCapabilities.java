package org.gephi.plugins.aiassistant.provider;

public record ProviderCapabilities(boolean streaming, boolean tools, boolean multimodal, int estimatedContextTokens) {
    public static ProviderCapabilities standard(int context) { return new ProviderCapabilities(true, true, false, context); }
}
