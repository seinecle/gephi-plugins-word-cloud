> Historical internal implementation reference. The current product and supported beginner workflow are documented in the repository README and docs/. General chat/MCP described below is not exposed by the first-steps panel.

# Text to Gephi architecture

## Modules and responsibilities

The installable unit is a single NetBeans module. Its Java packages deliberately keep provider protocol types out of the agent and Gephi tools:

- `agent`: bounded iterative loop, per-workspace in-memory conversations, events, fresh graph context, versioned system prompt;
- `provider`: neutral messages/tool calls plus OpenAI Responses, Anthropic Messages, and OpenAI-compatible adapters;
- `tool`: definitions, JSON schemas, validation, registry, normalized results, and handlers grouped by Gephi concern;
- `safety`: inline confirmations, Keyring secret storage, output limiting, and rolling workspace undo;
- `mcp`: loopback-only Streamable HTTP JSON-RPC facade adapting the shared registry;
- `ui`: Swing/NetBeans `TopComponent`, conversation, composer, activity, confirmation, onboarding, and settings.

Only Gson 2.13.2 (the version selected by Gephi 0.11.1) is bundled. Gephi/NetBeans APIs are module dependencies supplied by Gephi. Provider traffic uses JDK 17 `java.net.http.HttpClient`, avoiding a second Jackson/OkHttp/Netty graph inside NetBeans classloaders.

## Prompt and tool flow

```mermaid
flowchart LR
    U[User / MCP client] --> UI[Swing panel or MCP adapter]
    UI --> S[AgentSession]
    S --> C[Fresh bounded GraphContext]
    C --> P[ModelProvider]
    P -->|text deltas| UI
    P -->|tool calls| V[Registry schema validation]
    V --> R{Risk}
    R -->|read/reversible| X[Gephi handler]
    R -->|sensitive| Q[Inline confirmation]
    Q -->|accepted destructive| W[Rolling workspace snapshot]
    Q -->|accepted| X
    Q -->|refused/timeout| O[Structured refusal]
    X --> L[Bounded structured result]
    O --> P
    L --> P
    P -->|final answer| UI
```

The loop is iterative, never recursive, and stops after the configured number of tool cycles (12 by default). A deterministic policy sends only prompt-relevant tool categories; ambiguous actionable prompts safely fall back to the complete catalogue. Unknown names, unavailable tools, and schema-invalid arguments become structured failures and are never executed. Mutating calls are executed sequentially in provider order, while multiple read-only calls from one response use a bounded parallel executor. No graph object or lock survives between model turns.

Intent resolution is action-first for safe, conventional operations. The versioned prompt tells providers to derive reversible implementation details from the graph, installed capabilities, and documented defaults, and to ask only when missing information blocks execution or materially changes risk or target. A small deterministic policy adds request-specific guidance for lexical ambiguities models commonly mishandle: for example, `expand x2` is normalized as the Expansion layout's uniform `scaleFactor=2`, while explicit `X axis` wording is left untouched. The policy emits only derived instructions and never copies untrusted user text into the system section.

`ExplorationKnowledgeBase` provides lightweight local retrieval for broad or specialized exploration intents. Its versioned resource is divided into core, baseline workflow, analysis, communities, readability, filters, semantic, multipartite, dynamic, and import/export sections. A deterministic accent-insensitive router selects only relevant sections; unrelated chat receives none, avoiding both token cost and irrelevant advice. Every broad analysis/exploration/readability/beautification/preparation intent receives the same baseline regardless of wording or language: structural inspection, Louvain reuse/computation, degree sizing before ForceAtlas2, `adjustSizes=true`, community partition colors, Expansion factor 2, verification, top-degree ties, and a mandatory concise descriptive report. Narrow requests do not activate it. The knowledge is trusted plugin guidance placed before the separately delimited untrusted graph context.

The fresh graph context independently detects a node column whose id or title normalizes to `modularity_class`. When present it advertises an existing categorical community partition. The system prompt, metric catalogue, statistics tool description, and appearance tool description all share the invariant that this column must be reused and modularity must not be recomputed without an explicit request. The metric resolver rejects attempts to rank community ids numerically.

## Provider abstraction

`ModelProvider` accepts neutral `ChatMessage`, `ToolDefinition`, `ProviderRequest`, and `CancellationToken` values and emits streamed text plus neutral `ToolCall` values. It covers cancellation, hard request/stream deadlines, model context capability, authentication/permission/rate-limit/server error categories, and tool-use incompatibility.

- OpenAI maps tools and `function_call_output` identifiers to the Responses API and parses response SSE events. Within one prompt it chains tool cycles with `previous_response_id`, resends current instructions, sets a stable `prompt_cache_key`, and maps supported reasoning/verbosity controls.
- Anthropic maps system content, `tool_use`, and `tool_result` blocks to the Messages API and parses content-block SSE events.
- Compatible endpoints use streaming `/chat/completions` and reconstruct indexed `tool_calls` deltas.

The official provider SDKs were evaluated but not embedded because their transitive HTTP/JSON dependency graphs make an external single-NBM distribution more fragile and introduce avoidable NetBeans classloader collision risk. The public provider boundary makes a future SDK-backed adapter possible without changing the engine.

## Threading and locks

- Provider reasoning runs on a persistent named single-thread executor, never the EDT. Its provider and JDK HTTP client are reused until settings change, preserving HTTP keep-alive and TLS sessions.
- Independent read-only tools use a bounded three-thread executor; every mutator remains sequential.
- Connection tests use a dedicated named executor.
- Layouts run on a dedicated named executor and publish status; cancellation invokes `Layout.endAlgo` and interrupts the worker.
- Statistics run off the EDT; `LongTask.cancel` is connected to the prompt token when supported.
- MCP uses four named daemon workers and has bounded shutdown.
- Swing state updates and confirmations are marshalled to the EDT. Confirmation futures do not block the EDT.
- Graph read/write locks are acquired only around local graph operations and always released in `finally` blocks.
- No provider request occurs under a graph lock.
- Large mutations attempt to pause the visualization engine through guarded reflection and always resume it; absence of that optional implementation detail degrades safely.

Module shutdown cancels the active session, stops MCP, stops layouts, closes tool runtimes, and shuts down executors.

## Layout safety

Layouts are discovered from `Lookup` rather than hard-coded. The handler captures coordinates, validates property names/types, caps iterations, checks cancellation after every iteration, measures movement for early stabilization, and rejects non-finite or manifestly exploded coordinates. On failure it ends the algorithm and restores captured coordinates. By default `run_layout` waits off the EDT and returns the verified final status in the same tool result, avoiding model polling cycles; callers can request immediate asynchronous return or receive a bounded-wait timeout. `get_layout_status` and `stop_layout` remain available while the UI continues to respond.

## Statistics, filters, appearance, and I/O

Statistics and layouts discover builders contributed by other plugins. The generic statistic runner validates reflective setter names/types, connects Gephi long-task cancellation, reports created columns, and returns a bounded plain-text report summary. Named convenience tools resolve back to installed builders.

`MetricCapabilityCatalog` is the bridge between natural-language intent and Gephi's data model. It distinguishes values available at O(1) per node through Graph API accessors (degree, directed degrees, coordinates, size), numeric columns already materialized in the current table, and column families produced by installed statistics. The compact graph context advertises native metrics, while `list_metric_capabilities` provides the dynamic detailed catalogue. `rank_nodes_by_metric` and ranking appearance tools share the same resolver, so chains can reuse a column, request one necessary statistic, or bypass statistics entirely for native metrics.

Filters discover static and dynamic builders and use `FilterController`; reversible visibility queries are preferred. Appearance handlers operate on the visible graph and refresh the visualization if that optional service exists. Imports and exports delegate to Gephi controllers, validate normalized paths/extensions, require existing parents, and never silently overwrite.

## Undo invariants

The undo service stores the actual `Workspace` object and `Project`, never a mutable list index. Before replacing a snapshot it deletes only its previous known snapshot in the same project. Restore duplicates the snapshot, gives it the original name, opens it, deletes the modified workspace and hidden snapshot, and then reports counts. If duplication is skipped or fails, the confirmation explicitly says undo is unavailable.

## MCP protocol and security

The Java runtime's loopback `HttpServer` implements the small MCP surface used here (`initialize`, `ping`, `tools/list`, `tools/call`, and initialized notifications) over stateless Streamable HTTP at `/mcp`, protocol version `2025-06-18`. This avoids shipping the official Java SDK's Reactor/Spring/Servlet transport graph in the NBM while preserving protocol interoperability and the single shared tool registry.

The listener is created with the numeric loopback address, validates `Host`, has a 1 MiB request limit, uses constant-time bearer comparison, sends `Cache-Control: no-store`, and emits no CORS policy. Tokens live in Keyring. Sensitive calls always require a visible Gephi confirmation when external confirmations are enabled; otherwise they are refused.

## Tests

The test suite uses only local HTTP servers and in-memory secrets. It covers provider request mapping/SSE reconstruction/error mapping/timeouts, multi-tool loop behavior/cycle ceiling/cancellation, schema validation/unknown tools/output truncation, prompt-injection marking, risks/confirmations, workspace session identity, export paths, MCP Host/auth/refusal/shutdown, and registry uniqueness. Maven packaging performs NetBeans manifest dependency analysis; the final build also validates the plugin against the matching Gephi distribution and checks class major versions.
