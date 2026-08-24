package org.gephi.plugins.aiassistant.provider;

public record ProviderUsage(long inputTokens, long outputTokens, long cachedTokens, long reasoningTokens) {
    public static final ProviderUsage EMPTY = new ProviderUsage(0, 0, 0, 0);
}
