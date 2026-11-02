# Implementation prompt — Gephi assistant for your first steps

You are the coding agent responsible for implementing a complete, working beginner assistant inside Gephi Desktop. Inspect the existing repository, implement the changes, build the installable plugin, and verify the supported journeys. Do not stop at an architecture document, mockup, skeleton, or implementation plan. Make reasonable implementation decisions autonomously and document them. Ask only when a genuine blocker cannot be resolved from the repository or authoritative documentation.

## 1. Repository, identity, and attribution

The entire project lives at /home/waouh/gephiassistant on the user's machine/server. Work in that existing directory; inspect its layout and git status before choosing plugin/server subdirectories. Do not create a second unrelated checkout or overwrite existing work. The GitHub branch below is the lineage/reference, not permission to replace the local project with a fresh clone.

The operator's TypeSafe credential is already in:
/home/waouh/gephiassistant/private/private.properties

Read this file only server-side when needed. Inspect property names without printing their values; do not invent a property name if the file already defines one. Never output the key, dump this file, copy it into the plugin, or include it in build artifacts, logs, examples, commits or reports. Preserve its existing contents. Exclude private/ from version control, static serving, packaging and distributable archives; verify these exclusions. Use restrictive filesystem permissions and a server account with only the required access. If the file is absent in the execution environment, implement and test with a fake provider and document the deployment requirement without asking the user to paste the key into chat.

Repository reference:
https://github.com/seinecle/gephi-plugins-word-cloud/tree/feature/text2gephi

The current branch contains an assistant developed by Clément Levallois around Gephi Week 2026. Existing folder names, package names, module identifiers, and documentation may contain Text2Gephi, text2gephi, or word-cloud references. These are historical technical names, not the current product positioning.

The new public product name is exactly:
Gephi assistant for your first steps

Use that name consistently in the plugin display name, window title, welcome screen, settings, README, screenshots, installation instructions, and deliverable description. Do not market the product as Text2Gephi or as a general-purpose autonomous AI assistant. Technical identifiers can remain unchanged where that preserves upgrade compatibility and avoids unnecessary churn. Document any retained historical names. Inspect module identity and saved settings before renaming anything; do not create an accidental second installed plugin or lose existing credentials. Do not rename unrelated modules or remove legitimate historical attribution.

Give explicit, accurate credit to Matt Artz, whose original Gephi AI assistant idea and work inspired this development:
https://github.com/MattArtzAnthro/gephi-ai

Use the spelling Matt Artz. Credit Clément Levallois for this implementation and its deliberate beginner-oriented, guided-workflow direction. Do not imply that Matt designed, approved, or endorsed this new direction. Preserve existing license headers, adapted-code notices, LICENSE and THIRD_PARTY_NOTICES, and expand attribution where warranted. Include a concise credit in About and a fuller statement with visible URLs in README and notices. Distinguish intellectual inspiration from actual code reuse. Retain credit for Clément's Gephi Tutorials wherever their pedagogical synthesis is used:
https://seinecle.github.io/gephi-tutorials/

## 2. Product contract

Help a beginner reach a first meaningful result in Gephi while understanding what they are doing. The assistant explains briefly, offers a concrete action, executes when requested, checks the result, and offers the next step. Users may also perform supported steps manually in Gephi.

The experience is a graph of curated conversational steps, grounded in the actual Gephi workspace. It is not unrestricted chat. The workflow engine controls progression and permitted operations. Authored, localized explanations provide pedagogical content; verified local results supply factual values. AI is optional and narrowly used to interpret free-text answers into permitted decisions.

The entire button-based journey must work without an API key and without network access, except for deliberately opening external resources. Free-text interpretation uses a small operator-funded server service: plugin -> HTTPS routing service -> TypeSafe. Users need no TypeSafe account, key or login. Service outage, exhausted daily budget, rate limiting or uncertain interpretation must never block button navigation. Never require AI configuration at first launch.

Reuse sound existing functionality. Earlier inspection found Swing/NetBeans UI, a shared Gephi tool registry, provider infrastructure, graph context, cancellation, workspace snapshots, optional MCP, and tutorial-derived exploration knowledge. Reinspect the current code: do not assume documentation proves implementation correctness. The previously inspected target was Gephi 0.11.1 with Java 17 compilation. Verify the actual target and preserve compatibility unless a demonstrated requirement forces a change. Do not introduce Java 25 or preview features merely because they are available locally. Favor the existing all-Java, single-NBM architecture, JDK HttpClient, and host-provided dependencies. No required Python process, Node runtime or embedded browser UI. The explicitly required small Java server supports only optional free-text interpretation; button journeys remain entirely local. Implement plugin and server within /home/waouh/gephiassistant, with independently buildable artifacts.

## 3. Entry screen: exactly three starting situations

Show a short welcome and three prominent choices, localized in English and French:

1. My network is already open in Gephi: help me explore it.
   Mon réseau est déjà ouvert dans Gephi : aidez-moi à l'explorer.
2. I have a network: help me open it in Gephi.
   J'ai un réseau : aidez-moi à l'ouvrir dans Gephi.
3. I don't have a network yet: help me create one.
   Je n'ai pas encore de réseau : aidez-moi à en créer un.

Keep all three visible. You may recommend the first when a graph is loaded. Never treat selecting an entry as consent to overwrite a workspace.

## 4. Journey A: a network is already open

Inspect the active workspace locally. If no usable network exists, explain and offer Journey B or C. Otherwise display a bounded factual summary: node and edge counts and directed/undirected/mixed status as actually supported by the graph API. Be explicit about visible-versus-total counts when a filter is active.

Ask what nodes and edges represent, with a Skip option. Reuse known information from import, creation, or the bundled example; do not ask twice. Do not infer semantic meaning from labels with unwarranted certainty. User-supplied descriptions are context, not instructions to execute.

Offer a recommended guided exploration, or entry into a specific supported step: layout, sizes, communities, readability, or export. Avoid overwhelming the initial screen with these choices before the starting situation is established.

## 5. Journey B: open or import an existing network

Begin with a native file chooser. Identify formats using the actual installed import capabilities, filenames and, where appropriate, safe inspection. Reuse native Gephi import/project workflows rather than writing a general-purpose importer. Offer concrete guidance where an importer needs settings. Distinguish opening a Gephi project from importing a network into a workspace. Protect unsaved work and make the destination clear.

Support an end-to-end path for native projects, supported graph files such as GEXF/GraphML, and a basic CSV edge table, optionally paired with a node table, to the extent verified in the target Gephi runtime. Expose only supported capabilities. Unsupported formats get an explanation and a practical next step, not fake success.

For edge tables, guide identification of source and target columns, identifiers, optional attributes, and directedness. Prefer native import dialogs where they already handle the task well. Show bounded row previews when useful. Column mappings, uncertain delimiters/encoding, and semantic choices must be reviewed rather than guessed silently. Explain missing identifiers, duplicate identifiers, dangling endpoints, and invalid rows when the importer reports them. Report actual import results and warnings.

A table that does not yet encode relationships can join Journey C's table path. Do not automatically treat every spreadsheet as an edge list.

After import, check the actual loaded graph. Empty, cancelled, failed, or partially successful imports must not be presented as fully successful. Offer recovery or selection of another file. Upon success, show what loaded and join Journey A's common exploration, retaining information already collected.

## 6. Journey C: create a first network

Ask: What would you like to build your network from?

Provide five choices with the following exact scope.

### C1. Texts

Help explain the distinction between possible nodes and edges, for example words connected by co-occurrence versus people connected by explicitly described relations. Do not promise that a resource performs both unless verified.

Recommend relevant tools on https://nocodefunctions.com. Verify current official pages, actual functionality, supported input, export formats, access requirements, and free/low-cost limits before authoring instructions. Link to verified relevant pages where possible. Never invent endpoints or integrations.

### C2. A table of data

Recommend relevant nocodefunctions tools, explicitly including Gaze and Similarity Computer, according to their verified actual functions. Determine from their official documentation which user goals each serves; do not guess from their names.

Explain whether edges express relationships already present in the table or similarities calculated from attributes. Similarity is not automatically a real-world relationship. If the user already has a simple edge table, offer the direct import journey instead of requiring an external service.

### C3. An online source

Ask whether the data is bibliographic.

If yes, orient the user toward VOSviewer:
https://www.vosviewer.com

Explain the relevant construction/export workflow using verified official documentation. Verify the route for transferring results into Gephi; do not assume every VOSviewer export is natively importable. If a conversion is required, provide only a documented feasible path and verify it with a fixture, or state the limitation clearly.

If the source is not bibliographic, give short general advice: obtain data lawfully, identify entities and relationships, and prepare an importable network. Then end this branch gracefully, offering Back to start or I now have a file. Do not offer scraping, account access, arbitrary website troubleshooting, bespoke extraction, or an open-ended AI conversation to solve the collection problem.

### C4. A few people and relationships

Guide the user through creating nodes and edges manually in Gephi's Data Laboratory, using the actual controls available in the targeted version. Explain IDs versus labels and source/target endpoints with a tiny fictional example. Explain directedness when needed.

The user should perform the manual creation in native Gephi. The assistant observes relevant changes or rechecks when the user clicks Check my progress. Do not silently generate the graph as a substitute for teaching manual creation. Help recover from simple omissions, then join exploration once a usable graph exists.

### C5. I just want to discover Gephi

Introduce the Les Misérables network in a short authored explanation before offering Load example. Explain that nodes are characters in Victor Hugo's novel and edges represent co-occurrence according to the precise dataset's documented construction. They do not necessarily represent friendship. Explain edge weights only if present and documented.

Find an authoritative, redistributable dataset, verify its provenance and license, and bundle it when permitted so the example works offline. Do not fabricate its source, node count, edge count, weights, or exact definition of co-occurrence. Preserve dataset attribution and license. Compute/verify counts against the bundled fixture. Load it into a clearly identified new workspace, preserving the user's existing work, verify success, and enter exploration with its semantics already populated.

### External-resource handoff

Keep a persistent local journey checkpoint when opening an approved URL in the system browser. Show: Create and download your network with this tool, then return here. Offer I have my file, Show instructions again, and Back to start. I have my file enters Journey B.

Store curated resources declaratively with name, official URL, verified purpose, inputs, outputs, access/cost limitations, verification date and provenance. Prefer a small relevant set over a directory of links. Do not advertise perpetual free access or embed fragile price claims. If current external documentation is inaccessible, state exactly what could not be verified and use a verified homepage with conservative wording; do not invent detailed instructions.

## 7. Common exploration workflow

Implement the following coherent baseline and supported shortcuts. Make each step skippable where safe; do not run an entire styling pipeline without the user's choice. Use conditions to avoid unnecessary computation and offer existing results when valid.

1. Understand the loaded graph: counts, direction, semantics and active filters.
2. Lay out nodes to make the network readable, using a supported layout such as ForceAtlas2 with curated bounded settings appropriate to the graph. Explain what layout does and does not mean.
3. Size nodes by a clearly named degree measure. For directed graphs, explicitly distinguish total, incoming and outgoing connections when relevant. Degree is connectivity, not automatically social importance.
4. Identify and color communities. Explain structural grouping without inventing interpretations. Reuse existing compatible assignments when appropriate; treat community IDs as categories. A column's existence alone does not prove its values remain current after edits. Track or expose uncertainty about freshness and offer explicit recomputation when needed.
5. Improve readability: label visibility/size and supported spacing adjustments. Do not silently remove nodes or apply filters. Optional filters must explain what becomes hidden and how to restore visibility.
6. Read the result: explain the encodings actually applied and offer a modest factual summary from verified computations. Do not infer causal, sociological, or domain conclusions from the visualization.
7. Adjust, export an image, or finish with a concise record of completed and skipped steps.

The workflow should adapt to single-node, edgeless, disconnected, directed, weighted, filtered and larger graphs without assuming the same settings suit every case. It need not solve every analytical task. Surface unsupported conditions honestly. Place bounds on layout/statistic runtime and provide Stop. Do not equate a layout's numerical stopping criterion with a guarantee of visual quality.

Use the existing tutorial synthesis as input to authored content, not as an unquestioned recipe. In particular, mandatory community recomputation or an unconditional expansion factor of two must not occur merely because older code used them.

For export, use native file selection and supported exporters, clear format choices and useful beginner defaults. Request dimensions/resolution only where relevant. Do not require a technical DPI question to export a resolution-independent vector file. Verify actual file creation, handle overwrite explicitly, and never describe export as undoable.

## 8. Conversation and UI

Keep the native Swing/NetBeans docked panel. Present the current objective, a short explanation, usually two to four primary choices, and optional free text with wording such as You can also answer in your own words. The five creation sources can be a compact accessible list. Do not put an unrestricted Ask me anything composer at the center of the experience.

Authored texts should be concise, warm, and suitable for a beginner. Expose real Gephi vocabulary progressively, e.g. Arrange the nodes — ForceAtlas2. Include Why?, Explain more, I'm lost, Change goal, and supported navigation without duplicating all controls on every card. I'm lost should explain the current state and recommend a concrete next action using curated content.

Distinguish three things clearly: conversation history, navigating to an earlier step, and undoing a graph mutation. Back never implies Undo. Retrying must not replay a successful mutation. An old card must not execute against a different workspace without revalidation.

For each action: state the intended change, let the user invoke it, display real progress, verify success, then offer the next step. Preserve user-requested concise interaction; do not require confirmation for every harmless click. Sensitive/destructive operations and overwrites retain appropriate existing confirmations.

Allow manual interaction with Gephi. On resume or Check progress, inspect the actual workspace instead of trusting conversational memory. If the user changes workspace or invalidates prerequisites, explain and rebase the journey safely. Keep UI responsive, keyboard accessible, readable at narrow panel widths, and correctly localized in English/French. No remote HTML, no telemetry, no per-session transcript uploads.

## 9. Declarative workflow engine

Implement the conversational graph as versioned resources, separated from Java control logic. Choose a format consistent with current dependencies, such as JSON plus localization bundles. No visual workflow editor is needed.

Represent at least: stable step ID; localized content; prerequisites; permitted choices and intent descriptions; transition targets; optional action binding from an explicit allowlist; local postconditions; success/failure/cancellation/recovery paths; and pedagogical provenance where applicable. Do not embed executable scripts in the resources.

Separate authored workflow definitions, per-workspace session state, facts inspected from Gephi, optional intent resolution, action execution, and rendering. Choose suitable Java records/interfaces within the actual Java release. Keep provider protocol details out of workflow logic.

Validate unknown/duplicate IDs, missing action bindings/localizations, unreachable nodes, dead ends without an explicit finish/handoff, invalid references and automatic transition cycles. User-driven cycles are expected for adjusting/backtracking. Bound automated progression.

Track operation status so an action succeeds once and cannot be accidentally replayed by navigation or a duplicate click. Serialize mutations. Validate workspace identity and prerequisites immediately before execution and when accepting asynchronous results. Discard stale intent responses after the user changes step/workspace. Recheck actual state before confirming success.

Store local resumable progress where useful, including external handoffs, with a workflow version. If workspace identity or schema version cannot be safely reconciled after restart, ask the user to resume from a verified point. Never automatically replay mutations during restoration. Do not persist secrets or full graph data inside conversation state.

## 10. JEV routing through the small server service

### Architecture and provider contract

Implement plugin -> HTTPS routing service -> TypeSafe. The plugin contains only the public service URL, never a TypeSafe credential or a shared supposedly secret application token. No user account or API-key setup is required. The server owns the TypeSafe adapter, provider model selection, authoritative routing templates, input validation, rate limits, and global budget ledger. Keep interfaces separable for testing and future provider changes. The Gephi workflow engine and action execution remain local.

Read current official TypeSafe documentation and use its agent skill if available:
https://docs.typesafe.ai/
https://docs.typesafe.ai/primitives/choice

Verify current endpoint, authentication, request/response schemas, model identifier, limits, pricing, billable dimensions and confidence semantics. Do not infer OpenAI chat-completions compatibility or copy a stale API example. Use Choice to map a free-text answer into a finite allowed decision. Keep official pricing source and verification date with the server configuration; do not invent a per-request cost.

Build a small all-Java service, preferably reusing the project's conventions and JDK HTTP facilities or a lightweight Java framework if justified. No Spring stack or mandatory separate database service for this small prototype. A local transactional store such as SQLite is appropriate for the persistent budget/idempotency ledger. Keep the dependency choices compatible with deployment and document the server's Java requirement separately from the plugin's.

Load the operator credential from /home/waouh/gephiassistant/private/private.properties. Preserve the actual property name and existing properties. Keep credentials out of plugin settings and distribution. A personal-key path is not needed for this prototype; retained legacy provider settings must not confuse the first-steps UI.

### Narrow public endpoint, not an open AI proxy

Expose a versioned intent-routing endpoint, e.g. POST /v1/intent. Define and document the actual request/response schema. The plugin submits a request ID, workflow version, step ID, locale, user text and only the bounded enum/boolean context genuinely needed for this step. Reconstruct trusted questions, criteria and permitted decisions on the server from versioned resources shared with the plugin. Reject unknown steps, incompatible versions, unauthorized context fields and unsupported locales clearly.

Do not accept arbitrary model names, provider URLs, questions, criteria, system prompts, tool schemas or free-form conversation histories from clients. Do not forward arbitrary client JSON to TypeSafe. Prefer no previous free-text messages; resolve follow-ups from current step and bounded prior-choice IDs. No graph labels, attributes, files, paths or full graph uploads. Return only normalized intent, bounded uncertainty information and a request ID/status, not raw upstream responses or headers. The local engine revalidates the returned decision and current workspace before considering any operation.

Use HTTPS for public deployment, typically nginx in front of a loopback-bound service. Supply systemd and nginx configuration templates and local smoke-test commands. Do not invent a public domain or modify unrelated server services; discover existing deployment configuration and make the endpoint configurable. Finish all implementation and local checks even if the final public hostname/TLS setup must be supplied later. Do not claim production deployment without verification.

Anonymous access is intentional. Do not pretend an embedded token or an installation UUID authenticates a public plugin. Apply per-IP and global request-rate limits, a bounded queue, concurrency limits, request-body limits and timeouts before incurring provider costs. An initial configurable limit of 10 requests/minute/IP with burst 3 and at most 2 concurrent provider calls globally is reasonable. Only trust forwarded client-IP headers from the configured reverse proxy. Installation IDs, if used at all, are untrusted additional signals, not a substitute for the budget gate. Health endpoints expose no credentials, prompts or detailed budget/account state. Keep logs to minimal operational metadata, with no request text or authorization headers.

### Exact limit: 100 words per submitted user prompt

Every free-text prompt submitted in the assistant has a maximum of 100 words. This replaces the earlier proposed 1,000-character input limit. Show a live counter such as 42/100 words. Preserve over-limit drafts but disable submission and explain how to shorten them; do not truncate silently. Empty input is not submitted.

Implement the identical documented counting rule in plugin and server: a word is a maximal nonempty run of characters between Unicode whitespace separators (handle Unicode space characters including nonbreaking spaces consistently). Apostrophes and hyphens inside a run do not split it. Repeated spaces/newlines do not add words. Recount server-side; never trust a client count. Test that 100 words pass and 101 are rejected without a TypeSafe call.

The word limit is not sufficient as a resource bound. Add a separate maximum of 8,192 UTF-8 bytes for user text and 16 KiB for the complete incoming JSON body; a pathological single huge token must be rejected even if it counts as one word. Clearly distinguish the rare byte-limit error from the 100-word rule. Bound the full server-constructed TypeSafe request, including trusted templates/context, and account for all billable tokens. Reject oversized input before provider dispatch. Imported graph files and local semantic metadata are not text prompts and are not subjected to a 100-word file limit.

### Hard global TypeSafe budget: USD 1 per day

The maximum operator-funded TypeSafe API usage is USD 1.00 per calendar day for this service, shared across all users, IPs, instances and requests. It is not a per-user allowance and not an average. Use Europe/Paris as the explicit daily reset timezone and correctly handle daylight-saving changes. Keep day buckets in a durable transactional ledger under the project's private runtime storage; restarts must not reset consumption. Use integer sub-dollar units with conservative upward rounding or exact decimal arithmetic, never floating-point comparisons near the cap.

Before each chargeable provider dispatch, atomically reserve a conservative upper bound on the complete request's possible billable cost. Dispatch only if spent plus all outstanding reservations plus this reservation remains at or below USD 1.00. Bound every billed dimension using verified provider semantics, including fixed fees/minimum charges/output if applicable. The 100-word count alone is never a token-cost estimate. Use a documented proven upper bound or provider-supported hard token/cost limits, including serialization/template overhead. If a safe bound or trustworthy current tariff cannot be established, disable paid routing and use buttons rather than claiming an unverified hard cap.

Settle a reservation using verified actual usage only when billing semantics establish it; release only the definitively unused portion. Preserve the full reservation for ambiguous timeouts, connection failures, crashes after dispatch, or missing/unreliable usage metadata. Conservative loss of remaining daily capacity is acceptable; overspending is not. Do not refund a possibly billed request merely because the plugin disconnected. Disable automatic provider retries unless each attempt has a separate reservation or verified provider idempotency guarantees prevent duplicate billing. Honor Retry-After without scheduling uncontrolled background retries.

Use durable request-id idempotency with a request fingerprint to avoid duplicate billing after client retries; reject reuse of an ID with a different payload. Atomically coordinate reservations, dispatch ownership and settlement, and test process-crash recovery. A reservation marked pending at a crash stays charged conservatively unless non-dispatch can be proven. One active service process with a persisted ledger and an enforced singleton deployment is sufficient; if multiple instances are supported, use truly shared atomic accounting. Per-process counters are not sufficient.

At daily rollover, retain all old records and outstanding reservations. Avoid dispatching a request across its reserved day boundary; expire undispatched reservations and reacquire for the current day. Verify/document the provider's billing timing and any mismatch with Europe/Paris. If accounting cannot locate an uncertain cross-midnight charge safely, conservatively charge it against every affected day rather than releasing it prematurely. Test midnight, DST, simultaneous requests at the last available fraction of a dollar, and restart behavior. Block paid calls on ledger/configuration errors (fail closed).

Expose a structured DAILY_BUDGET_EXHAUSTED response when admission would exceed the cap, with a safe reset time. The plugin shows a short localized explanation that free-text help is temporarily unavailable and the buttons remain usable. Do not ask a beginner to pay, supply a key or troubleshoot the operator's account. Rate-limited/unavailable/configuration-error responses have similarly clear fallbacks.

This budget governs calls made by this service. Prefer a dedicated TypeSafe project/key and an additional provider-side hard spending limit if the provider actually supports one. Do not claim to constrain unrelated applications using the same account/key. Document tariff assumptions and the limits of local accounting honestly; unknown pricing or charge behavior must result in refusing paid dispatch, not a best-effort budget advertised as a guarantee.

### Intent correctness and data handling

Always include genuine none-of-the-above, ambiguous/multiple-intent, explanation/help and out-of-scope outcomes as applicable. Recognize shared navigation intents through a bounded scheme. Handle negation, conditional requests, typos, French and English. Never force every utterance into a substantive action.

Only a validated allowed decision may reach the local engine. Confidence is not proof of correctness. Establish thresholds using representative routing fixtures. Ask the user to choose between relevant alternatives when uncertain. Unsupported/malformed results, upstream 401/429, outages, exhausted budgets and timeouts fall back to buttons. Classification never bypasses local action permissions, prerequisites or confirmations.

Do not generate pedagogical prose, parameters, Java code, arbitrary tool names or new workflow steps with JEV. Parameter intentions map only to supported presets/forms. No automatic fallback to a general-purpose model. Deliver a real server-side JEV adapter and plugin client, not placeholders. Use local fake-provider fixtures to test failures and budgets without spending. Run only a small live smoke test if the private configuration is available and safe costing has been established; it goes through the exact same budget gate. Never bypass the cap for tests.

Explain briefly that free-text responses go through the operator's routing service to TypeSafe, while buttons and graph operations stay local. Send text only when explicitly submitted; no keystroke streaming or periodic background calls. Do not retain prompt bodies or full provider payloads in logs, caches or the budget ledger. Store bounded decision metadata and non-reversible request fingerprints only as needed for idempotency, with a documented retention policy. This service's funding is transparent to the user and requires no login.

## 11. Reuse, correctness, and restoration

Audit and reuse existing registry handlers, native APIs, confirmations, secrets, cancellation and UI components where sound. The old model-driven AgentEngine must not secretly orchestrate the beginner journey. Existing general chat/providers or MCP may remain internally if removing them would create risk, but do not expose a competing general-purpose experience or require MCP. Preserve MCP's existing disabled-by-default security if retained; do not expand its scope for this task.

All network requests, layouts, statistics and expensive inspection run off the EDT. UI updates run on the EDT. Never hold graph locks across network calls or user interaction. Release locks reliably. Cancel operations on shutdown or invalidation, and avoid reporting success after cancellation/failure.

The existing undo mechanism was documented primarily for destructive operations; verify its real coverage. If offering Undo for visual steps, actually implement restoration of the affected coordinates, sizes, colors, label settings or filter state, or use a validated workspace snapshot with clear limits. Handle large-graph memory limits and stale snapshots. Never display Undo when the action cannot be safely reversed; never undo unrelated manual edits silently.

Protect existing user code and uncommitted work. Inspect repository instructions and git status before modifications, use a suitable feature branch, and do not publish, push, release or contact other contributors without authorization.

## 12. Verification and acceptance

Use meaningful targeted tests for the state machine, resource validation, import/action contracts and the optional intent boundary. Do not rely solely on tests mirroring implementation or passing compilation.

Verify at minimum:
- All three entry points work without any end-user key or login; button journeys still work with the server unreachable.
- Empty workspaces route correctly; active filters and workspace switches are handled.
- A supported graph file imports, and a basic CSV edge table has a working guided path.
- Failed/cancelled/empty imports do not advance as successful.
- All five creation branches implement their specified scope and return paths.
- The Les Misérables explanation and fixture are attributed; loading preserves existing work and works offline.
- The manual creation instructions match the actual target UI.
- The guided exploration applies only requested operations, observes actual outcomes, and supports stopping, skipping and recovery.
- Navigation does not replay mutations; old/stale asynchronous results cannot mutate another workspace.
- Back and Undo behave differently; claimed undo actually restores the relevant state.
- The complete plugin -> server -> fake TypeSafe integration handles valid decisions, ambiguity, malformed responses, negation, unsupported input, incompatible versions, rate limits and outages without authorizing arbitrary actions.
- 100 words pass and 101 fail in both plugin and server; Unicode whitespace, apostrophes, hyphens, empty input, oversized single words and direct endpoint bypass attempts are covered.
- Concurrent admission, conservative reservation/settlement, duplicate IDs, client disconnect, ambiguous timeout, crash/restart, unknown pricing, exhausted budget, midnight/DST and ledger failure cannot circumvent the global USD 1/day gate. Use a fake clock and provider, not paid stress tests.
- Arbitrary prompts/models/URLs cannot be supplied to the public endpoint; rate/body/concurrency limits and trusted-proxy IP handling are tested.
- No TypeSafe secret/private file appears in git-tracked content, plugin NBM/JAR, server distributable, samples, logs or error responses; inspect safely without printing real secrets.
- Export produces a real valid file and handles overwrite/cancellation honestly.
- English/French content and the exact new public product name are present; obsolete public branding is removed except explicit historical/migration notes.
- Matt Artz attribution and all required notices remain in the packaged artifact.

Build the NBM using the repository's supported process. Launch the actual target Gephi with the plugin when the environment permits and exercise the principal paths. Inspect real UI rendering at ordinary and narrow widths. If desktop execution is unavailable, complete feasible build/integration checks, provide a concrete manual checklist, and state that UI verification remains outstanding. Never invent test results or claim a working API integration based only on a mock.

## 13. Deliverables

Deliver the implemented plugin and server within /home/waouh/gephiassistant, the installable NBM and independently runnable server artifact, plus:
- README covering positioning, installation, the three entry points, offline button operation, transparent server-backed JEV routing, the 100-word limit, service fallback and attribution.
- Server configuration documentation referencing private/private.properties without its values; an example configuration with placeholders only, systemd/nginx templates, local run commands, health checks and a deployment checklist.
- API contract, shared routing-resource version strategy, durable budget-ledger design, current verified pricing assumptions, Europe/Paris reset policy, minimal operational diagnostics and a documented operator kill switch.
- Maintainable English/French workflow resources and their validator.
- A compact Mermaid overview generated from or checked against implemented transitions, with separate diagrams where needed for readability.
- A verified external-resource catalog with source URLs and verification dates.
- Dataset provenance/license and appropriate third-party notices.
- Focused tests and a concise verification report identifying what ran and any remaining limitations.
- A concise change summary, build command, NBM/server artifact paths and developer guidance for adding a step or curated resource.

Implement the complete scoped prototype. Begin by auditing the repository and identifying what can be reused, then proceed through working vertical slices to the finished plugin. Do not stop after the audit, and do not broaden the product into a general Gephi agent, web scraper or research assistant.
