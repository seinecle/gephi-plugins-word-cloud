package org.gephi.plugins.aiassistant.mcp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import org.gephi.plugins.aiassistant.ToolCoreTest;
import org.gephi.plugins.aiassistant.safety.ConfirmationService;
import org.gephi.plugins.aiassistant.safety.InMemorySecretStore;
import org.gephi.plugins.aiassistant.safety.OutputLimiter;
import org.gephi.plugins.aiassistant.tool.GephiTool;
import org.gephi.plugins.aiassistant.tool.JsonSchemas;
import org.gephi.plugins.aiassistant.tool.ToolContext;
import org.gephi.plugins.aiassistant.tool.ToolDefinition;
import org.gephi.plugins.aiassistant.tool.ToolRegistry;
import org.gephi.plugins.aiassistant.tool.ToolResult;
import org.gephi.plugins.aiassistant.tool.ToolRisk;
import org.junit.jupiter.api.Test;

class McpServerTest {
    @Test
    void authenticatesListsToolsAndStopsCleanly() throws Exception {
        InMemorySecretStore secrets = new InMemorySecretStore();
        ToolRegistry registry = new ToolRegistry(new OutputLimiter(2000));
        McpServerManager server = new McpServerManager(registry, ConfirmationService.denyExternal(), ToolCoreTest.noUndo(), secrets, false, true);
        server.start(0);
        String auth = authorization(server);
        HttpClient client = HttpClient.newHttpClient();

        HttpResponse<String> unauthorized = client.send(HttpRequest.newBuilder(URI.create(server.url()))
                .POST(HttpRequest.BodyPublishers.ofString("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}"))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(401, unauthorized.statusCode());

        JsonObject response = post(client, server.url(), auth, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\"}");
        assertEquals("2025-06-18", response.getAsJsonObject("result").get("protocolVersion").getAsString());

        String url = server.url();
        server.stop();
        assertFalse(server.isRunning());
        assertThrows(Exception.class, () -> client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMillis(300))
                .header("Authorization", auth).POST(HttpRequest.BodyPublishers.ofString("{}")).build(), HttpResponse.BodyHandlers.ofString()));
    }

    @Test
    void destructiveExternalCallIsRefusedWhenExternalConfirmationsAreDisabled() throws Exception {
        ToolRegistry registry = new ToolRegistry(new OutputLimiter(2000));
        registry.register(new GephiTool() {
            private final ToolDefinition definition = new ToolDefinition("erase", "Erase", "Destructive test", JsonSchemas.object(), ToolRisk.DESTRUCTIVE, "test", false, 1000);
            @Override public ToolDefinition definition() { return definition; }
            @Override public ToolResult execute(JsonObject arguments, ToolContext context) { return ToolResult.success(new JsonObject(), "executed"); }
        });
        McpServerManager server = new McpServerManager(registry, ConfirmationService.allowAllForTests(), ToolCoreTest.noUndo(), new InMemorySecretStore(), false, false);
        try {
            server.start(0);
            JsonObject response = post(HttpClient.newHttpClient(), server.url(), authorization(server),
                    "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"erase\",\"arguments\":{}}}");
            JsonObject structured = response.getAsJsonObject("result").getAsJsonObject("structuredContent");
            assertEquals("refused", structured.get("status").getAsString());
            assertTrue(structured.get("message").getAsString().contains("disabled"));
        } finally {
            server.close();
        }
    }

    private static String authorization(McpServerManager server) {
        char[] token = server.token();
        try { return "Bearer " + new String(token); }
        finally { Arrays.fill(token, '\0'); }
    }

    private static JsonObject post(HttpClient client, String url, String authorization, String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("Authorization", authorization)
                .header("Accept", "application/json, text/event-stream").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        return JsonParser.parseString(client.send(request, HttpResponse.BodyHandlers.ofString()).body()).getAsJsonObject();
    }
}
