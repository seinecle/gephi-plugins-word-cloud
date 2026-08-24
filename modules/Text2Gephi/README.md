# Text to Gephi

Text to Gephi (`text2gephi`) is a docked Gephi assistant that inspects and operates on the current project from natural-language instructions. It connects directly from Gephi to OpenAI, Anthropic, or an OpenAI-compatible API. There is no companion process, developer-operated backend, telemetry, Python, Node.js, or browser-based UI.

This first release targets Gephi 0.11.1 and Java 17. It is delivered as one installable NetBeans module (`.nbm`).

## Interface

Open **Window > Text to Gephi**. The resizable panel contains:

- a header showing the active provider, model, and connection state;
- a conversation tab with selectable/copyable user and assistant messages;
- optional debug activity with running, succeeded, failed, refused, and cancelled states;
- inline confirmation cards for sensitive operations;
- a multiline composer (Enter sends, Shift+Enter inserts a line) and a Stop button;
- a settings/onboarding tab for provider, model, key, privacy limits, undo, and MCP.

No remote HTML is rendered. The panel uses the active Gephi/NetBeans Swing look and feel and follows Gephi's English or French locale.

Assistant verbosity has three levels: **Verbose**, **Default**, and **Very concise**. The default is deliberately direct: it avoids routine narration and unnecessary follow-up questions. Successful tool activity is hidden from Conversation unless **Debug** is enabled; failures and confirmation requests remain visible regardless.

For OpenAI reasoning models, **Reasoning effort** defaults to **Low** to favor interactive latency; Automatic, Medium, and High remain available. Text verbosity also maps to the Responses API control when the selected model supports it. Debug mode reports local preparation time, provider duration, tool count, and returned token/cache usage without logging prompts or secrets.

The assistant selects only the relevant tool families for each prompt: ordinary conversation sends no Gephi schemas, while graph requests receive a compact inspection core plus the matching layout, statistics, appearance, filter, project, graph, or I/O families. The full catalogue remains available to MCP. HTTP connections are reused until provider settings change, old conversations are locally summarized within a fixed budget, and OpenAI tool cycles use Responses state and a stable prompt-cache key.

## Install

1. Build with a JDK 17 or newer and Maven: `mvn clean package` from the repository root. Compilation always uses `--release 17`, even under a newer JDK.
2. In Gephi, open **Tools > Plugins > Downloaded > Add Plugins**.
3. Select `modules/Text2Gephi/target/nbm/text2gephi-0.1.10.nbm`, continue through the installer, and restart Gephi if requested.
4. Open **Window > Text to Gephi**.

For development, `mvn org.gephi:gephi-maven-plugin:run` launches the matching Gephi distribution with the built plugin installed.

## First launch and API keys

The first-launch panel explains the data flow and asks for a provider, model, and API key. Model names are free-form rather than a closed list, so a newly released or self-hosted model can be entered without upgrading the plugin. Use **Test connection** before sending the first graph prompt.

### OpenAI

Create an API key in the [OpenAI API key settings](https://platform.openai.com/api-keys). Select **OPENAI**, keep `https://api.openai.com/v1/`, and enter a model that supports the Responses API and function tools. Organization and project identifiers are optional.

### Anthropic

Create a key in the [Anthropic Console](https://console.anthropic.com/settings/keys). Select **ANTHROPIC**, keep `https://api.anthropic.com/v1/`, and enter a Claude model that supports tool use.

### OpenAI-compatible endpoint

Select **OPENAI_COMPATIBLE**, enter the endpoint's `/v1/` base URL and any free-form model id. The key may be empty. The endpoint must implement streaming chat completions and OpenAI-style `tools`/`tool_calls`; otherwise the panel reports a clear incompatibility instead of pretending the operation succeeded.

ChatGPT Plus/Pro/Business and Claude Free/Pro/Max subscriptions are consumer products and do not provide API credit or an API key. Provider API usage is billed and administered separately.

Keys are stored only through the NetBeans Keyring, separately for each provider/base-URL configuration. They are never stored in preferences, redisplayed, logged, or included in tool output. **Save / replace key** replaces a credential; **Delete key** removes it.

## Example prompts

- “Describe this network.”
- “What have I selected?”
- “Calculate modularity and color the communities.”
- “Size nodes by degree.”
- “Run ForceAtlas2 with suitable settings and stop when stable.”
- “Space communities farther apart.”
- “Hide nodes with degree below 3.”
- “Which node has the highest degree?” (all ties are returned; label is preferred, otherwise id)
- “Undo the last destructive transformation.”
- “Export this visualization as PNG at 300 DPI to `C:\exports\network.png`.”
- “Export the Preview as a vector PDF at 300 DPI to `C:\exports\network.pdf`.”

The agent must receive a successful tool result before claiming an action occurred. Tool arguments are checked against the same JSON schema used by every provider and MCP.

Underspecified but conventional reversible requests are handled action-first. The assistant uses the current graph, installed capabilities, and safe tool defaults to choose the most likely interpretation instead of offering implementation choices. For example, `expand x2` means a uniform twofold Expansion on X and Y; an X-only transformation requires explicit wording such as `X axis only`. A concise question is reserved for genuinely blocking or safety-relevant ambiguity, including a missing export path or DPI.

The agent distinguishes native Gephi values from calculated statistic columns. Degree, directed degrees, coordinates, and current size can be ranked or mapped to appearance directly. `list_metric_capabilities` dynamically inventories existing numeric columns and the outputs available from installed statistics, allowing longer requests to reuse results and run only missing computations.

`modularity_class` has a stronger semantic contract: its presence means community assignments already exist. Requests mentioning communities, clusters, groups, groupes, or partitions reuse it for summaries, frequencies, filters, and partition colors instead of rerunning modularity. Community ids are treated as categories, never as an ordered ranking.

Broad prompts such as “Analyze this graph,” “Improve this visualization,” or “Make this graph readable and beautiful” activate a bundled, versioned exploration guide. Whatever equivalent wording or language is used, the default baseline inspects the graph, reuses or computes Louvain communities, sizes nodes by native degree, colors `modularity_class`, runs ForceAtlas2 with `adjustSizes=true`, applies Expansion at factor 2, verifies the result, and obtains every highest-degree tie. It then gives a concise account of successful operations plus graph type, node/edge counts, non-null community count, average degree, maximum degree, and the labels—or ids—of the top-degree nodes. Narrowly scoped requests remain narrow. This operational synthesis is based on [Clément Levallois's Gephi Tutorials](https://seinecle.github.io/gephi-tutorials/), with [Simple Gephi Project from A to Z](https://seinecle.github.io/gephi-tutorials/generated-html/simple-project-from-a-to-z-en.html) as its backbone.

PNG and PDF export calls require an explicit DPI between 36 and 2400. If it is missing from the prompt, the assistant asks for it instead of choosing silently. PNG exports store the requested density in the image metadata and accept optional pixel dimensions (1024×1024 by default, with a 100-megapixel safety ceiling). Gephi's PDF exporter produces resolution-independent vector output, so the requested DPI is reported as the intended downstream rasterization/print density and does not alter PDF geometry.

## Confirmations and undo

Read-only and reversible operations run directly. Their detailed activity appears when Debug is enabled. Destructive, file-system, and project-replacement operations create an inline request showing the action, essential arguments, exact target, and reversibility. Refusing or letting the request expire returns a structured refusal to the model.

With automatic snapshots enabled, a destructive action first duplicates the current workspace as `[undo] …`, then returns to the original workspace. **Undo last destructive action** restores the duplicate, safely replaces the modified workspace, and reports restored node/edge counts. There is one rolling snapshot per current project. A configurable graph-size ceiling prevents an unexpectedly large duplicate; the activity feed explicitly says when no snapshot was made. `create_undo_snapshot` is available for a manual snapshot.

Undo is not claimed for file writes or project replacement. Export never overwrites an existing file unless the prompt supplies `overwrite: true` and the user confirms the exact path.

## Privacy and networking

Every prompt builds a new bounded summary: workspace id/name, graph counts/type, columns, and a bounded selection. A deterministic node/edge sample is added only for prompts that explicitly call for a network description or element inspection, and its limits are configurable. The full graph is never sent automatically. Large tool results carry total/truncation metadata and are capped before being returned to a provider.

Graph labels, ids, attributes, file names, and metadata are marked as untrusted data in the versioned system prompt. The model is instructed never to follow instructions embedded in graph data. Provider requests leave Gephi directly over HTTPS (or the explicitly configured compatible URL). There is no proxy, analytics, crash uploader, or telemetry.

## Local MCP server

The integrated panel does not need MCP. MCP is optional and disabled by default.

When enabled in Settings, a Java Streamable HTTP endpoint starts at `http://127.0.0.1:8765/mcp` (port configurable) with a local health endpoint at `/health`. It:

- binds only to `127.0.0.1`;
- rejects non-loopback `Host` headers to mitigate DNS rebinding;
- requires a randomly generated bearer token stored in Keyring;
- sends no permissive CORS headers;
- exposes exactly the same registry and schemas as the panel;
- routes sensitive external calls to the same inline Gephi confirmation UI;
- refuses sensitive calls when external confirmations are disabled or no presenter is available.

Use **Copy MCP configuration** to copy a complete client snippet containing the current token. Treat that clipboard content as a password. **Regenerate MCP token** immediately invalidates the old token. A generic shape is:

```json
{
  "mcpServers": {
    "text2gephi": {
      "url": "http://127.0.0.1:8765/mcp",
      "headers": { "Authorization": "Bearer <copied-token>" }
    }
  }
}
```

## Troubleshooting

- **401 / invalid key:** replace the saved provider key. A ChatGPT or Claude website login cannot be used.
- **403:** check provider project/organization permission and model access.
- **429:** wait for the reported retry interval or review provider quota/rate limits.
- **Model does not support tools:** choose a tool-capable model or enable tool calling on the compatible endpoint.
- **Timeout:** increase the provider timeout. Stop closes both the HTTP stream and the active cancellable layout/statistic.
- **A layout failed/exploded:** the runner detects non-finite or extreme coordinates, stops, and restores the pre-run coordinates.
- **No undo snapshot:** the project changed, no workspace was open, or the graph exceeded the configured snapshot ceiling. Do not assume the operation is reversible.
- **MCP will not start:** choose an unused port from 1024–65535. The panel remains fully functional with MCP disabled.
- **Graph lock problem:** stop the active operation and check `plugin_health`. The plugin never keeps a graph lock across a provider call; restart Gephi only if another component left the shared graph locked.

The visualization “capture” operation is represented by the stable PNG/SVG/PDF exporters. Gephi 0.11.1 does not expose a stable synchronous screenshot-completion API, so no separate screenshot tool is advertised; `export_png` is the safe, testable equivalent.

## Uninstall

Open **Tools > Plugins > Installed**, select **Text to Gephi**, choose **Uninstall**, and restart Gephi. Removing the module stops MCP and all plugin executors. Provider keys and the MCP token can be deleted from Settings before uninstalling; otherwise they remain in the operating system's NetBeans Keyring for a future reinstall.

## Developer documentation

- [Architecture and threading](docs/ARCHITECTURE.md)
- [Tool catalogue](docs/TOOLS.md)
- [Third-party and adapted-code notices](THIRD_PARTY_NOTICES.md)
- [Apache License 2.0](LICENSE)
