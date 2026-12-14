# Routing-service operations

Java 17 runtime; independently built shaded JAR. No Spring, separate database, user login, telemetry or text logs.

## Local checks

```sh
mvn -B -ntp -f server/pom.xml clean verify
testdir=$(mktemp -d)
printf 'port=19065\nruntime.directory=%s/runtime\n' "$testdir" > "$testdir/fake.properties"
java -Drouting.config="$testdir/fake.properties" -jar server/target/routing-server-0.2.1.jar --fake
# In another terminal. Use Ctrl+C in the first terminal when finished.
curl --fail http://127.0.0.1:19065/health
```

Do not run the desktop regression at the same time. It uses the same diagnostic port. The production process owns 9065.

Default health exposes only `status: ok` (not account/budget details). The distributable defaults return CONFIGURATION_ERROR without paid dispatch. The explicitly accepted operator-local tariff policy can enable real requests. For development only, add `--fake`; the synthetic ledger reserves 0.20 USD-equivalent units/request to exercise exhaustion quickly, but no actual provider is called. Use a separate runtime directory for diagnostics, **never delete or reuse a paid ledger**.

A valid smoke request is in [the API contract](api-budget.md). No TypeSafe key is needed for fake tests. Do not run paid stress tests.

## Credentials and configuration

The existing file is `/home/waouh/gephiassistant/private/private.properties`. Its values and contents were preserved; only permissions were restricted. The operator subsequently supplied a dedicated TypeSafe key in the existing property `typesafe.api` (verified 2026-09-28 without displaying its value). Operator-local `private/routing.properties` selects that property; the distributable sample intentionally leaves `credential.property` blank. The operator reports that no per-key provider spending cap is available; this was not independently checked in the account dashboard. Never paste a value into chat or put it in the sample/plugin/service unit.

The server loads the specified property from that private file if selected. The pre-deployment operator-local `private/routing.properties` selects `billing.policy=published-tariff-conservative-v1`. Production is now managed only by `gephi-firststeps-routing.service`, using `/etc/gephi-firststeps/routing.properties`; do not launch a second manual server or use a fresh ledger. Missing credentials/configuration do not affect the plugin's offline journeys. There is no credential-setting UI for beginners. A key alone never enables paid dispatch: the operator must explicitly select the accepted billing policy. This is a local tariff-based USD1/day control, not a provider invoice guarantee.

`port`, `runtime.directory`, `credential.file`, `credential.property`, `billing.policy`, and `proxy.trust.loopback` are the supported configuration names. `runtime.directory` must be shared by the single active service, outside static roots; preserve the SQLite/WAL and fingerprint key over restarts.

## Kill switch, diagnostics and deployment

Create `private/runtime/routing/routing.disabled` to refuse routing without stopping local buttons; remove it to restore the current admission policy (including whether the accepted billing policy is selected). Stopping the systemd unit is an additional kill switch. Normal output logs only startup/mode, not submitted text, prompts, account data, authorization or upstream errors.

The [systemd unit](../server/deploy/gephi-firststeps-routing.service), [production configuration](../server/deploy/production.properties), [nginx zones](../server/deploy/nginx-production-zones.conf) and [scoped locations](../server/deploy/nginx-production.locations.conf) were installed on 2026-09-28 following explicit operator deployment authorization. The generic standalone-host [nginx example](../server/deploy/nginx.conf.example) remains a template, not installed. The existing HTTPS `nocodefunctions.com` server gains one scoped include; its original routes and frontend are preserved.

Production endpoints:
- `POST https://nocodefunctions.com/v1/intent` — anonymous bounded intent routing, not an arbitrary model proxy.
- `GET https://nocodefunctions.com/gephiassistant/health` — only `{"status":"ok"}`.
- `https://nocodefunctions.com/gephiassistant/` — historical 0.2.0 NBM, curated package and SHA256 download links. The current assistant is distributed from [Nocode Functions](https://nocodefunctions.com/gephi-plugins/) via the [separate release workflow](release.md).

The dedicated `gephi-firststeps` account has no login shell. PID1 loads the original credential through **LoadCredential** into a service-only readonly credential directory; the original private file remains unchanged, mode0600, without broadening home/secret access. `ProtectHome=yes` hides home directories inside the service. The **original** `/home/waouh/gephiassistant/private/runtime/routing` directory is bind-mounted privately into the unit at `/var/lib/gephi-firststeps-routing`; this is an alias of the same ledger/lock/fingerprint files, NOT a second/copied accounting directory. Accounting files are now owned by the dedicated service account with modes0700/0600. The mandatory bind mount and ExecStartPre mountpoint check prevent a service startup against an unbound fresh runtime.

The Java17 server runs from `/opt/gephi-firststeps/current/routing-server-0.2.0.jar`, not the mutable build target. Only the public download allowlist is exposed by nginx; private storage, config, repository, server filesystem paths and all unlisted `/gephiassistant/` paths are denied. Request text/auth/IP headers are not retained in inference access/error logs. Nginx replaces X-Real-IP, strips caller Authorization/Cookie/forwarded-IP headers, refuses oversized requests, applies per-IP/global limits and disables upstream retries. The server still applies its own validation/rate/concurrency/budget gates.

See [deployment evidence and rollback](deployment.md).

Deployment checklist:

1. Review and explicitly accept the conditional tariff/clock assumptions, or leave billing.policy disabled. Never represent the local control as a provider-side hard invoice cap.
2. Choose an actual hostname and TLS certificate. Do not expose bare HTTP publicly.
3. Use a dedicated service account. On this host LoadCredential grants access only to the selected private credential within the unit; a mandatory private bind mount grants access only to the original runtime ledger. Do not relax private-directory permissions or copy secrets into releases.
4. Use one canonical ledger path, a single systemd unit and the process lock. ProtectSystem/ProtectHome/NoNewPrivileges restrict the service. Back up ledger/key securely, not in artifacts.
5. Install reviewed configs; explicitly enable trusted-loopback-proxy mode only when nginx replaces X-Real-IP. No direct remote bind, permissive CORS, arbitrary prompt/model endpoint, or embedded authentication token.
6. Validate nginx configuration and health; verify HTTPS request schema, body/time/rate bounds and safe errors from the actual public endpoint.
7. The public URL is already the default for fresh plugin profiles; existing preferences are preserved. No user key is needed. Verify fallbacks while stopping the service or activating the kill file.
8. Do not run `--fake` behind a production public proxy or claim real JEV quality from fake fixtures.

The server supports only one active instance sharing the persistent local ledger. Distributed/multi-host accounting is intentionally not supported. Upgrading workflow resources requires rebuilding plugin and server together; incompatible versions are rejected, never silently mapped.

Anomaly shutdown: changed provider model or absent/malformed/excess input usage creates `routing.disabled`. Inspect the cause without dumping upstream payloads; only after reviewing tariff/account assumptions should the operator remove the file and restart. Existing accounting and the fingerprint key must be retained.
