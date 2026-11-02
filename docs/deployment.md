# Production deployment — 2026-09-28

Explicit operator instruction: “deploie”. The prior conditional published-tariff policy remains accepted; deployment does not convert that local accounting into a provider invoice guarantee.

## Live surface and frozen release

- Plugin download/install page: **https://nocodefunctions.com/gephiassistant/**.
- Optional intent service: **https://nocodefunctions.com/v1/intent**; HTTPS on the existing domain/certificate, no invented DNS name.
- Safe health: **https://nocodefunctions.com/gephiassistant/health**.
- Unit: `gephi-firststeps-routing.service`, enabled at boot and active after verified restart; dedicated no-login user `gephi-firststeps`, Java17.
- Release: `/opt/gephi-firststeps/releases/20260928T130349Z-7d3111edd5df` selected by `/opt/gephi-firststeps/current`; server is not executed from the mutable checkout. Public download files are a narrow allowlist; the server filesystem path itself is not exposed.
- NBM SHA256: `34981126ee908a7705f6818e8cd5bd56c19bd07fce84507adcfe5a0e279f2f49`.
- Server JAR SHA256: `7d3111edd5df287ad7ca57ee160a2867a8f1a966ae85bd6b07e79fbdfdbc754f`.
- No Git commit/push, update-center publication, automatic installation on a user's desktop or unrelated application deployment.

Fresh plugin profiles have the public endpoint preconfigured, no user key/account. Existing saved endpoint preferences are preserved, including an intentionally empty offline setting. No text is sent at startup: only explicit Submit. The new public URL and structured pre-body proxy429 handling were included in the final **68-test Java17 plugin build**, with an action/no-matching-ID rejection regression. The previously verified server **18-test** build is unchanged. The previous actual-Gephi84-check UI/native-action QA remains applicable; this change is endpoint/default/error handling, not a visual or graph-operation redesign. Public client integration is tested separately below.

## Isolation and unchanged accounting

Original private credential remains mode0600 under mode0700 private storage, contents unchanged. PID1's LoadCredential exposes it read-only only inside the service's credential directory; the dedicated UID cannot read the original home path directly. `ProtectHome=yes`, `ProtectSystem=strict`, a reduced capability set, private temporary/device namespaces and bounded heap/memory/tasks restrict the runtime.

The original operator ledger stays at `/home/waouh/gephiassistant/private/runtime/routing/budget.sqlite`. Its directory is privately bind-mounted into the unit at `/var/lib/gephi-firststeps-routing`. **The device and inode of the database match in the service namespace and original storage**; no copied/reset/second budget ledger was created. The mountpoint is mandatory before Main starts. Directory/files are owned by the dedicated service UID, modes0700/0600. To inspect or back up accounting from outside the unit, use privileged read-only SQLite operations, not a second server. Preserve the fingerprint key and uncertain charges.

The nginx main vhost differs from its backup only by the assistant-location include. Scoped http-level zones and locations apply per-IP/global limits,16KiB body cap, bounded proxy timeouts, replaced real-IP and stripped Authorization/Cookie/forwarded headers, no upstream retry/cache and no inference access/error retention. Existing HTTP→HTTPS redirect, certificate, frontend root and other application locations remain unchanged. No permissive CORS or embedded client token was added.

## Observed public proof

`target/qa/deployment-verification.json` contains **33 passing assertions** (not independent semantic test cases):

- Actual shipped plugin IntentClient → public HTTPS → real Jev1.13.0 returned `OK / explore`, confidence **0.99**, **637 validated input tokens**.
- Exactly one new paid attempt for deployment verification: full **USD0.003** retained. The prior six smoke calls remain in the same ledger; daily conservative charges are **USD0.021** at this snapshot. Token-derived costs are not an invoice and no refund is made.
- Identical public request ID/body returned the cached decision, before and after actual service restart; no additional dispatch/accounting row. Prior records/charges survive restart; SQLite integrity is `ok`.
- Temporary scoped maintenance kill file returned503 CONFIGURATION_ERROR before reservation, then was removed. Schema invalid400, oversized413, non-POST denied. Six invalid-only burst requests with spoofed IP headers produced **[400, 400, 400, 429, 429, 429]** and safe structured429 responses. No paid stress/automatic retry.
- Health is only status; download page200 and downloaded NBM bytes match the tested local artifact.
- Private properties, runtime, `.git` and server-path URLs under `/gephiassistant/` return404. Nginx UID cannot read canonical accounting; credential permissions are restrictive.
- Nocodefunctions homepage bytes match before/after exactly; Entourages health remainsUP. Only nginx was reloaded for an additive scoped config; other application services were not restarted.

Evidence: `target/qa/plugin-deploy-build.log`, `deployment-install.json`, `deployment-live-intent.json`, `deployment-verification.json`. Metadata only; no TypeSafe key, raw provider payload, submitted text or graph upload. Bundle/NBM public checksums and confidential artifact audit are rerun after packaging. Broad French/typo/all-step semantic calibration remains unmeasured; the six local smoke fixtures and one public entry fixture do not establish general accuracy.

Installation preflight rolled back once when the first request immediately after asynchronous nginx reload still saw the old SPA route; no paid inference occurred. Polling only health resolved readiness. The download-page exact-slash alias was corrected and verified. These were deployment readiness/static-route corrections, not paid retries.

## Operations and rollback

```sh
sudo systemctl status gephi-firststeps-routing.service
sudo systemctl restart gephi-firststeps-routing.service
curl --fail https://nocodefunctions.com/gephiassistant/health
```

To disable new paid admission while preserving buttons/service, create `routing.disabled` in the original private runtime (root/dedicated UID, mode0600). Never remove an existing anomaly kill file without reviewing its cause. A service stop is the emergency alternative:

```sh
sudo systemctl disable --now gephi-firststeps-routing.service
```

Secure pre-install backups: `/home/waouh/gephiassistant/private/deployment-backups/20260928T130349Z` (original nginx config, SQLite snapshot, fingerprint key, owner metadata). To remove this **first** deployment:
1. Stop/disable the dedicated unit. Preserve the **current** ledger and fingerprint key; **never overwrite it with the older snapshot after any dispatch**.
2. Remove only the exact assistant include from `nocodefunctions-prod.conf`, and the dedicated assistant zones/snippet. Compare the remaining vhost with its backup; do not overwrite concurrent unrelated changes. `nginx -t`, then reload nginx.
3. Remove only this unit/config/current symlink if desired; retain the frozen release and accounting backups for audit. Keep the dedicated UID while it owns accounting, or restore the recorded original owner under privileged maintenance with service stopped.
4. For a later artifact rollback, switch only `/opt/gephi-firststeps/current` to a verified compatible release and restart the dedicated unit. Do not roll back/reset accounting. This is the first release, so there is no earlier public Gephi release to select.

Rollback preparation and initial preflight rollback were exercised; final live release rollback was not deliberately triggered after the successful deployment. No automated daily paid health checks are installed; normal health is free and uses no provider.
