package org.gephi.plugins.aiassistant.provider;

@FunctionalInterface
public interface ProviderStreamListener {
    void onTextDelta(String delta);
    ProviderStreamListener NONE = delta -> { };
}
