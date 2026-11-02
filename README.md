# Gephi assistant for your first steps

A native docked beginner guide for **Gephi 0.11.1**, compiled for **Java 17**. It helps you understand a graph, choose one concrete action, verify it, and take the next step. It is **not unrestricted chat or an autonomous agent**.

## Install and start

1. Build with `mvn -B -ntp -f modules/Text2Gephi/pom.xml clean verify` (JDK 17+; bytecode release 17).
2. In Gephi: Tools → Plugins → Downloaded → Add Plugins. Select
   `modules/Text2Gephi/target/nbm/text2gephi-0.2.1.nbm`, install and restart if requested.
3. Open Window → **Gephi assistant for your first steps**.

There is no first-launch account, key, provider or MCP configuration. Choose:

- **My network is already open in Gephi: help me explore it.**
- **I have a network: help me open it in Gephi.**
- **I don't have a network yet: help me create one.**

The plugin follows Gephi’s native language setting (restart after changing it): **English, French, simplified Chinese (Mandarin), Italian and German**. Unsupported languages fall back to English. Gephi 0.11.1 does not list Italian in its language menu; launch it with the native `--locale it:IT` option. See [native localization and verification](docs/i18n.md). All buttons and graph operations work offline. Only deliberate external-resource handoffs open your system browser.

Creation offers texts, a table, a bibliographic/general online source, manual Data Laboratory creation, or a bundled attributed **Les Misérables** example. The example creates a named **new workspace**, not an overwrite. Existing graph files/projects and CSV tables use Gephi's installed native workflows; review the report and select a new destination. Cancelled, unchanged or empty imports are not called successful.

## Guided exploration

The five localizations use everyday terms: networks, elements, links and groups. The size controls count all links, links coming in or links going out; ForceAtlas2 is explained as a first arrangement to try. The free-text instruction asks what you want to do with the network; privacy details remain in Settings. See [the wording pass](docs/wording.md).

Inspect visible/total counts and actual directedness; optionally describe node/edge meaning locally. Then choose or skip:

1. Arrange nodes with bounded ForceAtlas2 (single-node/edgeless fallback).
2. Size by total degree, or directed incoming/outgoing degree.
3. Compute/color structural communities, or explicitly reuse assignments with uncertain freshness.
4. Show labels or optionally spread coordinates slightly.
5. Read the actual action record; adjust, save SVG/PNG or finish.

No automatic analysis/styling pipeline, filters or graph deletion. Layout/statistics expose Stop. Partial changes can remain after stopping. **Back is navigation, not Undo**; the guide does not offer visual Undo. Export is never described as undoable. Completed actions cannot replay via Back/resume; repeating requires an explicit Repeat control. Large/unsupported graphs receive native-control guidance rather than unbounded computation.

## Optional free-text routing

“You can also answer in your own words” submits at most **100 words**, with a live counter and preserved over-limit draft. Each word is a maximal run between Unicode whitespace/space separators; apostrophes/hyphens stay inside words. The identical server rule also rejects text above 8,192 UTF-8 bytes and JSON bodies above 16 KiB.

Only explicitly submitted text, locale, current step/version, request ID and an empty bounded context object go to the operator's routing service, then to TypeSafe **JEV Choice**. No graph labels, graph files, attributes or transcript uploads. Buttons, graph permissions and confirmations remain local. Suggested text choices are shown for confirmation, not silently executed. No end-user key/login is needed, and there is no embedded application secret.

**Current safety state:** following explicit operator acceptance, the server can use the published-tariff conservative policy: **USD 0.003 reserved per attempt**, no refunds for completed/error attempts, and **USD 1.00/day global local accounting** in Europe/Paris (at most 333 attempts on an otherwise empty day). This is a **local tariff-based control, not a TypeSafe-enforced cap or an absolute invoice guarantee**. Operator-local configuration selects the policy; distributable defaults remain disabled. Pinned model/usage checks, singleton transactional accounting, idempotency and no automatic retries remain enforced. Missing/invalid/over-limit usage or changed model halts paid admission and signals a persistent kill switch. See the verification report for the small budget-gated real smoke test; fake tests remain free.

The public service is deployed at **https://nocodefunctions.com/v1/intent** on the existing HTTPS domain. Fresh plugin profiles use that endpoint by default; text is sent only on explicit Submit. Existing saved service settings are preserved, including an empty offline setting. Settings (gear) now offer an explicit message-sending checkbox; turn it off for strictly offline use. The address is kept for later and is editable under Advanced options. The public download at **https://nocodefunctions.com/gephiassistant/** still serves **0.2.0**. **0.2.1 is built and verified locally, not deployed**; the production router still accepts EN/FR only until the matching server update is deployed. Local buttons and explanations in all five languages work without that update. See [server operations](docs/server.md), [API/budget design](docs/api-budget.md) and [verification](docs/verification.md).

## Server and developer commands

```sh
mvn -B -ntp -f server/pom.xml clean verify
java -jar server/target/routing-server-0.2.1.jar            # distributable defaults: paid dispatch closed
java -Drouting.config=/path/to/isolated-diagnostic.properties -jar server/target/routing-server-0.2.1.jar --fake  # separate diagnostic runtime, never the paid ledger
curl http://127.0.0.1:9065/health
```

Artifacts build independently; no Python/Node/browser runtime is required by either artifact. `scripts/qa` uses a test-only Java agent and Xvfb to exercise actual Gephi; it is not packaged. [Developer guide](docs/developer.md), [verified resources](docs/resources.md), [dataset provenance](docs/dataset.md), [workflow diagram](docs/workflow.md).

`private/` is ignored and never packaged. Preserve `private/private.properties`; never copy its values into configuration samples, plugin settings, issues or logs. The routing ledger and fingerprint key belong under private runtime storage, not under a web root.

## Credits, license and retained names

**Matt Artz**'s original Gephi AI assistant idea and work inspired this development:
https://github.com/MattArtzAnthro/gephi-ai

**Clément Levallois** implemented the deliberate beginner-oriented, guided-workflow direction. This does not imply Matt designed, approved or endorsed that direction. Historical direct code adaptations are identified in the existing source comments and [third-party notices](modules/Text2Gephi/THIRD_PARTY_NOTICES.md); intellectual inspiration and code reuse are distinct.

Pedagogical synthesis is informed by Clément's **Gephi Tutorials**:
https://seinecle.github.io/gephi-tutorials/

Apache License 2.0; existing license headers and adapted-code notices are preserved. The NetworkX-derived dataset includes its BSD-3-Clause license. The historical `Text2Gephi` directory, `text2gephi` Maven/module identity, package names and `AssistantTopComponent` ID remain for upgrade compatibility, not public branding. Legacy provider credentials/preferences are not renamed or deleted, but the beginner panel never invokes the general AgentEngine or starts MCP.
