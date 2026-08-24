package org.gephi.plugins.aiassistant.provider;

import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.Objects;

public final class ProviderConfiguration implements AutoCloseable {
    public enum Kind { OPENAI, ANTHROPIC, OPENAI_COMPATIBLE }
    private final Kind kind;
    private final URI baseUri;
    private final String model;
    private final char[] apiKey;
    private final Duration timeout;
    private final String organization;
    private final String project;

    public ProviderConfiguration(Kind kind, URI baseUri, String model, char[] apiKey, Duration timeout, String organization, String project) {
        this.kind = Objects.requireNonNull(kind); this.baseUri = Objects.requireNonNull(baseUri);
        this.model = requireText(model, "model"); this.apiKey = normalizeApiKey(apiKey);
        this.timeout = Objects.requireNonNull(timeout); this.organization = organization; this.project = project;
    }
    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(name + " is required");
        return value.trim();
    }
    private static char[] normalizeApiKey(char[] value) {
        if (value == null || value.length == 0) return new char[0];
        int start = 0, end = value.length;
        while (start < end && Character.isWhitespace(value[start])) start++;
        while (end > start && Character.isWhitespace(value[end - 1])) end--;
        char[] copy = Arrays.copyOfRange(value, start, end);
        for (char character : copy) {
            if (character <= 0x20 || character == 0x7f) {
                Arrays.fill(copy, '\0');
                throw new IllegalArgumentException("The saved API key contains invalid characters; replace it in Settings");
            }
        }
        return copy;
    }
    public Kind kind() { return kind; } public URI baseUri() { return baseUri; } public String model() { return model; }
    public char[] apiKey() { return apiKey.clone(); } public Duration timeout() { return timeout; }
    public String organization() { return organization; } public String project() { return project; }
    @Override public void close() { Arrays.fill(apiKey, '\0'); }
}
