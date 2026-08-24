package org.gephi.plugins.aiassistant.provider;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

public final class HttpProviderSupport {
    private static final ScheduledExecutorService DEADLINES = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r, "text2gephi-provider-deadlines");
        thread.setDaemon(true);
        return thread;
    });
    private final ProviderConfiguration configuration;
    private final HttpClient client;
    public HttpProviderSupport(ProviderConfiguration configuration) {
        this.configuration = configuration;
        this.client = HttpClient.newBuilder().connectTimeout(configuration.timeout()).followRedirects(HttpClient.Redirect.NEVER).build();
    }
    public URI endpoint(String relative) {
        String base = configuration.baseUri().toString(); if (!base.endsWith("/")) base += "/";
        return URI.create(base).resolve(relative);
    }
    public void stream(String relative, JsonObject body, Map<String, String> fixedHeaders, CancellationToken token, BiConsumer<String, JsonObject> eventConsumer) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint(relative)).timeout(configuration.timeout())
                .header("Content-Type", "application/json").header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        fixedHeaders.forEach(builder::header);
        char[] key = configuration.apiKey();
        try { if (key.length > 0 && !fixedHeaders.containsKey("x-api-key")) builder.header("Authorization", "Bearer " + new String(key)); }
        finally { Arrays.fill(key, '\0'); }
        CompletableFuture<HttpResponse<InputStream>> future = client.sendAsync(builder.build(), HttpResponse.BodyHandlers.ofInputStream());
        AtomicBoolean timedOut = new AtomicBoolean();
        AtomicReference<InputStream> activeBody = new AtomicReference<>();
        ScheduledFuture<?> deadline = DEADLINES.schedule(() -> {
            timedOut.set(true);
            future.cancel(true);
            InputStream input = activeBody.get();
            if (input != null) try { input.close(); } catch (IOException ignored) { }
        }, configuration.timeout().toMillis(), TimeUnit.MILLISECONDS);
        token.onCancel(() -> {
            future.cancel(true);
            InputStream input = activeBody.get();
            if (input != null) try { input.close(); } catch (IOException ignored) { }
        });
        try {
            HttpResponse<InputStream> response;
            try { response = future.get(configuration.timeout().toMillis() + 1000, TimeUnit.MILLISECONDS); }
            catch (TimeoutException e) { future.cancel(true); throw timeout(e); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new ProviderException(ProviderException.Kind.CANCELLED, "Provider request interrupted", e); }
            catch (CancellationException e) { if (timedOut.get()) throw timeout(e); if (token.isCancelled()) throw cancelled(e); throw network(e); }
            catch (ExecutionException e) {
                Throwable cause = e.getCause();
                if (timedOut.get() || cause instanceof HttpTimeoutException) throw timeout(cause);
                if (token.isCancelled()) throw cancelled(cause);
                throw network(cause);
            }
            token.throwIfCancelled();
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw httpError(response);
            InputStream input = response.body();
            activeBody.set(input);
            try (input; BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String event = "message"; List<String> data = new ArrayList<>(); String line;
                while ((line = reader.readLine()) != null) {
                    if (timedOut.get()) throw timeout(null);
                    token.throwIfCancelled();
                    if (line.isEmpty()) { dispatch(event, data, eventConsumer); event = "message"; data.clear(); }
                    else if (line.startsWith("event:")) event = line.substring(6).trim();
                    else if (line.startsWith("data:")) data.add(line.substring(5).stripLeading());
                }
                if (timedOut.get()) throw timeout(null);
                dispatch(event, data, eventConsumer);
            } catch (IOException e) {
                if (timedOut.get()) throw timeout(e);
                if (token.isCancelled()) throw cancelled(e);
                throw new ProviderException(ProviderException.Kind.NETWORK, "Provider stream ended unexpectedly", e);
            } finally { activeBody.set(null); }
        } finally { deadline.cancel(false); }
    }
    private static ProviderException timeout(Throwable cause) { return new ProviderException(ProviderException.Kind.TIMEOUT, "Provider request timed out", cause); }
    private static ProviderException cancelled(Throwable cause) { return new ProviderException(ProviderException.Kind.CANCELLED, "Provider request cancelled", cause); }
    private static ProviderException network(Throwable cause) { return new ProviderException(ProviderException.Kind.NETWORK, "Provider connection failed", cause); }
    private static void dispatch(String event, List<String> lines, BiConsumer<String, JsonObject> consumer) {
        if (lines.isEmpty()) return; String data = String.join("\n", lines); if ("[DONE]".equals(data)) return;
        try { JsonElement parsed = JsonParser.parseString(data); if (parsed.isJsonObject()) consumer.accept(event, parsed.getAsJsonObject()); }
        catch (RuntimeException e) { throw new ProviderException(ProviderException.Kind.INVALID_RESPONSE, "Invalid JSON in provider stream", e); }
    }
    private static ProviderException httpError(HttpResponse<InputStream> response) {
        String body = ""; try { body = new String(response.body().readNBytes(4096), StandardCharsets.UTF_8); } catch (IOException ignored) { }
        String message = safeError(body); int status = response.statusCode(); Long retry = response.headers().firstValue("retry-after").flatMap(v -> { try { return java.util.Optional.of(Long.parseLong(v)); } catch (NumberFormatException e) { return java.util.Optional.empty(); } }).orElse(null);
        ProviderException.Kind kind = switch (status) { case 401 -> ProviderException.Kind.AUTHENTICATION; case 403 -> ProviderException.Kind.PERMISSION; case 429 -> ProviderException.Kind.RATE_LIMIT; default -> status >= 500 ? ProviderException.Kind.SERVER : ProviderException.Kind.INVALID_RESPONSE; };
        return new ProviderException(kind, message.isBlank() ? "Provider returned HTTP " + status : message, status, retry, null);
    }
    private static String safeError(String body) {
        try { JsonObject o = JsonParser.parseString(body).getAsJsonObject(); JsonElement e = o.get("error"); if (e != null && e.isJsonObject() && e.getAsJsonObject().has("message")) return e.getAsJsonObject().get("message").getAsString(); if (e != null && e.isJsonPrimitive()) return e.getAsString(); }
        catch (RuntimeException ignored) { }
        return body.replaceAll("(?i)(bearer|api[_-]?key)\\s+[^\\s,]+", "$1 [redacted]").strip();
    }
}
