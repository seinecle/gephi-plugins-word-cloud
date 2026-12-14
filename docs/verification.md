# Historical verification — 2026-09-28

For the December 0.2.1 feature review and test evidence see [review.md](review.md).

## Delivered scope

**Gephi assistant for your first steps**, module/server version 0.2.0, shared workflow firststeps-1. Implementation is in this checkout on feature/first-steps; no commit or push. The initial local verification below preceded the subsequently authorized production deployment recorded at the end; unrelated applications are preserved.

Artifacts:
- `modules/Text2Gephi/target/nbm/text2gephi-0.2.0.nbm`
- `server/target/routing-server-0.2.0.jar`
- Curated package and SHA256 sums: `target/deliverables/`.

Historical artifact/module names preserve upgrade identity; public name is the new name.

## Builds and automated checks

Both independent `mvn -B -ntp -f <pom> clean verify` builds passed under Temurin **Java 17**, compiler release 17. This host requires `MAVEN_SKIP_RC=1 MAVEN_OPTS=""` when selecting JDK17 because its global Maven startup otherwise adds a Java25-only flag. No project Java25/preview feature was introduced.

- Plugin: **68 tests**, zero failures/errors/skips in the final deployment build (59 preserved baseline tests + 9 focused tests). The prior local build had 67; deployment adds a safe proxy-rate-limit/no-matching-ID-action regression test.
- Server: **18 tests**, zero failures/errors/skips (including the accepted-tariff policy tests).
- Workflow/resource validators and generated Mermaid drift check passed.
- Private-value artifact audit passed without displaying any private values. It checks tracked/untracked distributable sources, actual NBM and nested JARs, server JAR, test/build/QA logs, private exclusion/permissions, notices/resources and class major version 61. `private/private.properties` contents were not modified; values never used in the plugin or samples.

Focused coverage: Unicode word separators including NBSP/figure/narrow space/NEL, apostrophes/hyphens, 100/101 words, empty/pathological tokens/UTF-8 bytes; workflow invalid references/translations/actions/unreachable/dead ends/automatic cycles; resource host/metadata references; session restoration/no replay; dataset endpoints/counts/weights/license; actual Gephi graph direction/degree sizes/filter/stale guards; strict public protocol and duplicate JSON keys/unknown fields/context/version/UTF-8; Choice adapter contract/model/error responses without retries; complete HTTP-body size/time limits including a stalled body after headers.

Budget tests use fake clocks/providers and integer units: 16 simultaneous last-fraction admissions, singleton ownership, durable duplicate IDs/conflicts/cache, conservative timeouts, restart, an actual child-JVM halt after dispatch, client socket disconnect (no refund), midnight reacquisition/guard, 23/25-hour DST days, carried uncertain charges, ledger error fail-closed, exhausted daily cap, provider concurrency, rate/body gates and untrusted forwarded-IP headers. All automated budget/stress tests use fake providers; no paid stress test. A separate small operator-accepted real smoke test is documented below.

## Actual Gephi Desktop 0.11.1 execution

`bash scripts/run-desktop-qa.sh` launches the real Linux target with Java17, an isolated user/cache/preferences directory, Xvfb, the built module cluster and a test-only Java agent. The agent is not in either distributable. The fake service has a separate isolated ledger; operator runtime accounting is not reset for tests.

Report: `target/qa/desktop-report.txt`, **84 passing checks**, including button lookup assertions (not 84 independent journeys):

- Registered dock is mounted in the target runtime. Three entry choices render at ordinary approximately 240px dock width; separate 320px English/French rendering is inspected.
- 101-word Unicode draft stays intact with Submit disabled; 100 enables Submit. Empty Journey A remains usable while the configured routing endpoint is unreachable.
- All five creation branches navigate within their specified scope. External uploads/accounts are not invoked by this test.
- Attributed offline Les Misérables fixture creates a new named workspace with **77 nodes / 254 weighted undirected edges**, preserving the earlier workspace and semantic description.
- Explicit ForceAtlas2, degree sizing, Modularity/category colors and Overview/Preview labels run in real Gephi. No action pipeline runs on entry. Back retains completed-operation status rather than undoing/replaying it.
- Filtered graph distinguishes stored 77 from visible 1; stale workspace action is refused; single-node/edgeless layout has finite coordinates; pre-cancelled actions are not reported successful.
- Real Data Laboratory **Add node** dialogs accept Alice/Bob Labels and assign IDs; **Add edge** native endpoint selectors/Undirected control create the relation. Empty/missing-edge progress stays recoverable; successful manual creation joins exploration.
- Native file chooser cancellation does not mistake the unchanged previous graph for a successful import.
- **End-to-end native CSV GUI:** file chooser → spreadsheet wizard with Source/Target preview and explicit Edges table → native settings/report/New workspace → verified 2 nodes/1 edge → assistant report-review check → common exploration.
- Installed native GEXF, GraphML, CSV and VOSviewer-compatible GML importers validate and commit fixtures with measured 2 nodes/1 edge; directed inspection/incoming degree are exercised.
- Native `.gephi` project save/reopen round-trip succeeds.
- Native SVG and PNG exports create nonempty valid files; unapproved overwrite is rejected.
- Actual plugin IntentClient → local Java HTTP service → **fake** provider resolves a French entry decision. Server tests separately cover ambiguity/negation/errors/caps; this is not live JEV validation.

Images: `target/qa/desktop-welcome.png`, `desktop-result.png`, `desktop-narrow.png`, and `panel-welcome.png`, `panel-result.png`, `panel-narrow-en.png`, `panel-narrow-fr.png`. Full captures may include the host's own update/telemetry notifications; panel-only captures paint the actually mounted Swing component to avoid those unrelated overlays. Nothing enables telemetry. The helper closes its scoped runtime; native X11 shutdown messages can occur when Xvfb is terminated, after assertions have completed.

## Honest remaining limits

- **The local tariff-based policy is accepted, not an absolute invoice guarantee.** Default distributable configuration still refuses paid dispatch; the private operator configuration explicitly opts in. Published-rate assumptions do not prove all account surcharges/minimum/rejection/timing dimensions. A six-fixture smoke test is not broad semantic calibration; French/typo accuracy and production thresholds remain insufficiently measured.
- Public hosting was initially deferred, then explicitly authorized and implemented as described in the deployment evidence below. Broad semantic calibration, provider invoice reconciliation and tariff/account change monitoring remain operator concerns.
- The optional paired node-table GUI, malformed/partial native import warning reports, complete downloaded-NBM installation GUI, manual crash/reopen checkpoint interactions, very large real datasets and all target-platform combinations are not exhaustively desktop-tested. Native APIs, local state/guard/error logic and the basic CSV GUI are tested; no blanket claim of importer source fidelity.
- External nocodefunctions/VOSviewer functionality/access was checked against current official pages/docs, but no remote job, account login, upload or actual VOSviewer construction/export was performed. A local GML transfer fixture is verified, not a claim of executing VOSviewer.
- Layout/statistics cancellation is cooperative, not a hard real-time kill of a native iteration. Partial changes can remain; no visual Undo is offered. Arbitrary collection/research/conversion and unsupported graphs remain outside scope.

## Concise additional manual checklist

1. Install the NBM through Downloaded Plugins on a fresh Gephi0.11.1; inspect existing installation upgrade and retained settings without exposing credentials.
2. CSV: change delimiter/encoding deliberately, cancel bad previews; try paired Id/Label node table, duplicate/missing IDs/dangling endpoints, partial/error reports and an empty graph. Review each native warning; use a new destination.
3. Switch workspace/filter during a long layout/statistic; Stop and recheck partial changes. Repeat explicitly, skip, and finish without assuming Undo.
4. Save/reopen a project; accept the verified local checkpoint manually; no operation should auto-replay. Test an external handoff checkpoint without uploading data automatically.
5. At ordinary/narrow widths and in EN/FR, open optional text/help/history/settings; test rate-limit/budget/outage messages with the local fake service. No beginner key/account workflow should appear.
6. Production only after reviewed costing assumptions and dedicated service permissions: singleton ledger backup, kill switch, actual public HTTPS body/rate/error checks and representative JEV calibration.

## Initial operator credential setup (before conditional-policy acceptance)

2026-09-28: the operator supplied a dedicated TypeSafe key in `private/private.properties`, property `typesafe.api`, and reports no per-key spending cap. Agent-created `private/routing.properties` selects the existing property without copying its value. Both files are ignored, mode0600 under mode0700 private storage; credential contents are preserved. A short Java17 local server startup/health/intent check passed: valid request returns503 CONFIGURATION_ERROR before paid admission. No TypeSafe network call or API-key authentication test was made; this is local credential loading, not proof of upstream authentication. No unit was installed and the local test server was stopped. At that initial stage paid routing remained disabled pending authoritative per-call billing bounds; the later explicit policy acceptance below supersedes that local gate decision, not the invoice caveat.

## Operator-accepted conditional policy and real smoke

2026-09-28: the operator explicitly accepted local conservative tariff-based control rather than an absolute provider invoice guarantee. Private operator configuration now selects `published-tariff-conservative-v1`; the example configuration remains disabled. Full USD0.003 is committed before each attempt, with USD1/day global calendar-day accounting (Europe/Paris), no successful/error refunds and no automatic retries. Existing ledger and fingerprint key are retained; schema migration adds nullable validated input-token metadata without resetting charges. Model/usage anomalies halt admission and signal a persistent kill file.

The final server Java17 build passed **18 tests** with zero failures/errors/skips. Added tests prove default-off/direct-dispatch refusal, accepted reservation, malformed/out-of-limit usage shutdown, 333 actual stub-adapter calls consuming USD0.999 and refusal of call334, duplicate cache/no second call, full error reservation across restart and legacy-ledger migration preserving charges. These are fake-clock/provider tests, not paid stress tests. Plugin source was unchanged by the policy update; its prior 67-test build and 84-check actual-Gephi QA remain applicable.

A bounded real smoke started at **2026-09-28 12:43:44 UTC**, through the **actual plugin IntentClient → temporary loopback Main server → real TypeSafe Jev1.13.0 adapter**, using the canonical private operator SQLite ledger and supplied dedicated credential. No provider bypass, retry, account upload, graph action or public service was involved. Exactly six requests completed, all matching the predeclared acceptable outcomes:

| Fixture | Locale | Expected | Observed normalized result | Confidence | Input tokens |
| --- | --- | --- | --- | --- | --- |
| 1 | fr | explore | explore | 0.98 | 637 |
| 2 | en | open | open | 0.99 | 620 |
| 3 | fr | create | create | 0.98 | 634 |
| 4 | en | HELP | HELP | 1.00 | 613 |
| 5 | en | NONE or AMBIGUOUS | AMBIGUOUS | 0.67 | 611 |
| 6 | fr | AMBIGUOUS | AMBIGUOUS | 1.00 | 639 |

The negated request is safely ambiguous rather than affirmative consent; the two-alternative French request is also ambiguous. These six entry fixtures are a smoke test, not an accuracy/calibration study for all workflow steps.

All six operator ledger records are COMPLETED, with bounded token metadata. Daily conservative charges increased from **USD0.000 to USD0.018**, retaining every USD0.003 reservation. Total observed input tokens: **3754**; multiplying by the published USD0.042/M input rate gives **USD0.000157668 as a tariff estimate only**, not a reconciled provider bill. No local refund is made. On that day, absent additional/carried charges, 327 further attempts fit the local cap. No kill switch was triggered.

Reproducible developer-only command: `python3 scripts/run-paid-smoke.py --accept-six-paid-attempts`; running it again makes new paid attempts and consumes additional capacity. Report: `target/qa/paid-smoke-report.json` (normalized outcomes, request IDs and bounded accounting metadata; no credential/raw provider payload/text). The temporary server was stopped after the test, port9065 no longer listens, and no systemd/nginx/public deployment was installed. The final curated package contains updated server/docs, not the private configuration/ledger/key or QA helpers.

## Subsequent authorized production deployment

The operator then requested “deploie”. Public HTTPS intent service and plugin downloads are live on the existing nocodefunctions.com host. Final plugin build:68 tests; unchanged server build:18 tests. Dedicated service is active/enabled, restart persistence and 33 bounded public/isolation assertions passed, with one additional real request / USD0.003 retained. Total observed daily local reservation:USD0.021. The earlier “no public deployment” / “temporary server stopped” statements above describe the pre-deployment stages, not current production state. See [deployment evidence, exact release and rollback](deployment.md).

## Local 0.2.1 localization update (not deployed)

The earlier checks above describe 0.2.0. The new native five-language implementation and its independent build/desktop proof are documented in [i18n.md](i18n.md). The public release and server remain 0.2.0; no paid provider call was made for localization QA.

## Beginner wording follow-up — unreleased 0.2.1

All 23 cards and the active UI vocabulary are simplified in all five languages. The exact requested French free-text sentence is used. See [wording changes and preservation](wording.md) and [current native locale evidence](i18n.md). This updates the local 0.2.1 artifacts only, not production.
