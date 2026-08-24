package org.gephi.plugins.aiassistant.provider;

public interface ModelProvider {
    String id();
    ProviderCapabilities capabilities();
    ProviderResponse complete(ProviderRequest request, CancellationToken cancellation, ProviderStreamListener listener);
}
