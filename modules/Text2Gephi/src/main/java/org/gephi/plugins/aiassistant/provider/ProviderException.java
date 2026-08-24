package org.gephi.plugins.aiassistant.provider;

public final class ProviderException extends RuntimeException {
    public enum Kind { AUTHENTICATION, PERMISSION, RATE_LIMIT, SERVER, TIMEOUT, NETWORK, INCOMPATIBLE_MODEL, INVALID_RESPONSE, CANCELLED }
    private final Kind kind; private final int statusCode; private final Long retryAfterSeconds;
    public ProviderException(Kind kind, String message) { this(kind, message, 0, null, null); }
    public ProviderException(Kind kind, String message, Throwable cause) { this(kind, message, 0, null, cause); }
    public ProviderException(Kind kind, String message, int statusCode, Long retryAfterSeconds, Throwable cause) {
        super(message, cause); this.kind = kind; this.statusCode = statusCode; this.retryAfterSeconds = retryAfterSeconds;
    }
    public Kind kind() { return kind; } public int statusCode() { return statusCode; } public Long retryAfterSeconds() { return retryAfterSeconds; }
}
