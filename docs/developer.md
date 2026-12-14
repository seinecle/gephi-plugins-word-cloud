# Developer guide and implementation audit

## Lineage and reuse

This directory initially contained only `prompt/` and `private/`, no Git repository or source checkout. The reference branch was fetched **into this same directory**, preserving those files. Baseline commit: `9ba44de981714b8c376caf0d7b855975f61ae096`. The assistant lives on `feature/first-steps`. See the [release guide](release.md).

Audit found the Java Swing/NetBeans dock, identity `org.gephi.plugins.text2gephi`, target Gephi 0.11.1/release17, registry handlers, legacy provider/agent loop, snapshots, cancellation and disabled-by-default MCP. The existing 59-test baseline compiled and packaged. (Current test totals are in [the review](review.md).)

Reuse: public Gephi/NetBeans APIs and the same registered TopComponent/action IDs; CancellationToken; existing native PNG DPI writer; preserved adapted-code notices, key settings and historical handlers. The old AgentEngine/provider UI/MCP remain internal but are not started or invoked by the beginner panel. New bindings capture a workspace-specific GraphModel instead of blindly calling handlers whose workspace lookup could change mid-action. No visual Undo is advertised; existing destructive snapshot coverage is not repurposed into a false visual Undo promise.

## Code and data boundaries

- `shared/src/main/resources/firststeps/workflow.json`: version, localized steps/choice labels, allowed intents/transitions, prerequisites, action binding, postcondition description and failure/cancellation/recovery/provenance.
- `shared/.../Workflow.java`: validates definitions, hydrates the five native language bundles, and generates Mermaid.
- `firststeps/I18n.java`: native NetBeans `NbBundle` lookup using Gephi’s locale; no plugin-specific language preference. See [localization source, generation and tests](i18n.md).
- `shared/.../Session.java`: navigation/history, revision and completed/skipped operation state. Restore does not execute anything.
- `shared/.../TextLimits.java`, `IntentProtocol.java`, `BoundedHttp.java`: identical text/JSON/protocol boundaries for plugin/server.
- `firststeps/GephiFacts.java` captures the visible graph under a read lock. A lightweight identity and version check detects edits while a dialog or request is open.
- `firststeps/GuideChoices.java` checks the same prerequisites in the panel, Help, optional suggestions and worker. Keep the workflow IDs stable. Cover new restrictions in GuideChoicesTest.
- The sizing observation may show a local name or string ID. Keep it transient. Store only numeric results in checkpoints.
- `firststeps/GephiActions.java`: explicit bounded action allowlist implementation; captured models, native exporters and result checks.
- `firststeps/FirstStepsPanel.java`: native responsive rendering, local checkpoints, optional semantic descriptions and explicit choice execution. One worker serializes actions off the EDT; a separate optional-intent worker cannot hold up local buttons; UI updates are on the EDT. Workspace switches cancel/discard old work, network responses are revision-checked, and graph locks never span network/dialogs.
- `firststeps/IntentClient.java`: HTTP boundary only; no provider credential/template knowledge.
- `server/...`: loopback HTTP admission, trusted workflow reconstruction, real Choice adapter, fake diagnostic provider, rate/concurrency gate, singleton transactional ledger.

Checkpoint keys use project unique ID + workspace ID, hashed for preferences. On reopening, the user explicitly resumes only after inspection; schema mismatch/unusable graph rebases safely. Progress, handoff and bounded semantic descriptions stay local. No graph or full transcript is persisted in a session. Completed records are reused as history, not replayed; native/manual edits may invalidate appearance and are not silently undone.

## Add a step or resource

1. Add a stable ID with English/French title/text/Why content and choices in workflow.json. Include provenance, meaningful prerequisites and explicit terminal/handoff or outgoing edges. Add matching IT/DE/zh copy and exact choice IDs to `scripts/i18n/workflow-translations.json`, then regenerate native bundles with `scripts/generate-localizations.py` (`--check` must pass).
2. For an action, add a binding to `Workflow.ACTIONS`, implement only that bounded local operation in GephiActions/controller, and add actual postcondition/error/cancellation tests. Never put scripts in JSON or accept a tool name from text.
3. Ensure missing/duplicate IDs, missing translations/actions, unknown targets, unreachable nodes, dead ends and automatic cycles fail validation. Current flow is entirely user-driven: there are no automatic mutation transitions.
4. Run both independent Maven verifications, then update the checked diagram using `scripts/generate-workflow-docs.py`; `--check` detects drift.
5. Bump the workflow version for incompatible definitions/routing semantics. Plugin and server share the exact same checked-in source/resource directory; rebuild them together and reject mismatched clients.
6. For resources, update resources.json only after reading current official documentation/UI. Include verified purpose/input/output/access/date/provenance, and no perpetual-free promise. Preserve a documented limitation when details cannot be verified. Add an explicit approved resource binding and localized handoff; do not accept arbitrary URLs from user text.
7. Run desktop QA proportionally for changed rendering/operations. The Java agent is test-only, isolated from user preferences, and excluded from deliverables.

## Execution limits

ForceAtlas2 uses at most 500 iterations with a 10-second iteration-start deadline; Modularity receives cooperative cancellation at 15 seconds. These are not hard preemption of a native iteration. Stop/cancellation may leave partial visual or assignment changes; no success is accepted after cancellation. Graph-size admission bounds avoid offering these helpers for large graphs; native controls remain available.

Network exchanges cap the complete body and elapsed time (including a stalled body after headers): client 4 KiB/12 seconds, JEV 32 KiB/8 seconds. There are no automatic retries.

On a machine whose global Maven startup adds Java-25-specific flags, build under JDK17 with `MAVEN_SKIP_RC=1 MAVEN_OPTS="" JAVA_HOME=/path/to/jdk17`; this bypasses that machine-local startup file, not project tests. The deliverables themselves require only Java 17-compatible APIs/bytecode.

After successful checks, `python3 scripts/package-deliverables.py` creates an explicit-allowlist bundle and checksums; `python3 scripts/audit-artifacts.py` checks real private values against source/log/artifact bytes without printing them. These Python helpers are developer-only, not a runtime dependency. Never broadly archive this directory or private runtime storage.

## Accepted conservative billing policy

Operator consent is explicit configuration, not implied by a supplied key: `billing.policy=published-tariff-conservative-v1`. Distributable defaults remain disabled. The real adapter reserves USD0.003 before each attempt through the canonical SQLite ledger; completed calls/errors are not refunded and automatic retries are absent. Validated input-token counts are nullable audit metadata (legacy ledgers are migrated without resetting charges). This is conditional tariff-based accounting, not an invoice guarantee. An anomalous model/usage halts admission and signals the persistent kill switch.

Before production installation only, optional developer-only `python3 scripts/run-paid-smoke.py --accept-six-paid-attempts` compiles a Java17 probe using the actual plugin IntentClient, temporarily starts the operator server, sends at most six EN/FR fixtures, stops on service/configuration errors without retry, and stops its server. It never reads the key or resets the ledger; all attempts consume the same operator budget. Its bounded metadata report is in `target/qa/paid-smoke-report.json`. Re-running spends additional capacity: do not use it as an automatic health check.

The paid-smoke helper must not be run while production is active. Production now owns the canonical runtime under a dedicated UID and systemd private bind mount; never create a second ledger for paid QA. Deployment proof uses one explicitly bounded public client request plus cached/non-paid checks. Root-run `scripts/verify-production.py` uses a previously completed public request ID; it does not request a fresh inference, but briefly toggles the maintenance gate and restarts the unit, so run only during authorized maintenance.
