# Routing API and durable budget

Verified 2026-09-28; shared workflow version **firststeps-1**.

## Public contract

`POST /v1/intent`, `Content-Type: application/json`, UTF-8:

```json
{
  "requestId": "42e9f99d-184b-45bd-9227-f1237b40ff25",
  "workflowVersion": "firststeps-1",
  "stepId": "start",
  "locale": "en",
  "text": "My graph is already open",
  "context": {}
}
```

Only these six fields are accepted. ID: 16–64 ASCII letters/digits/hyphens. Locale in the 0.2.1 server: `en`, `fr`, `zh`, `it` or `de` (native `zh_CN` is normalized to protocol `zh` by the plugin). The deployed 0.2.0 server still accepts EN/FR only until the matching update is released. Context must currently be empty: no context data is genuinely necessary for this prototype. Unknown fields, duplicate JSON keys, unsupported types/locales/steps/versions, excess nesting and invalid UTF-8 are rejected before provider dispatch. Clients cannot supply models, URLs, questions, criteria, instructions, history or graph data.

Response example:

```json
{"requestId":"42e9f99d-184b-45bd-9227-f1237b40ff25","status":"OK","intent":"explore","confidence":0.99}
```

Only step choices and bounded navigation/help outcomes are normalized. `NONE`, `OUT_OF_SCOPE` and `AMBIGUOUS` are genuine outcomes. A provisional conservative gate requires confidence ≥0.80 and winning probability ≥0.85. These are not measured JEV accuracy claims: representative fake fixtures test boundary behavior, and production semantic calibration remains outstanding. The plugin reconfirms substantive choices and revalidates workspace/prerequisites.

Statuses: `OK`, `AMBIGUOUS`, `CONFIGURATION_ERROR`, `UNAVAILABLE`, `BUSY`, `IN_PROGRESS`, `ID_CONFLICT`, `RATE_LIMITED`, `DAILY_BUDGET_EXHAUSTED` (with safe ISO instant `resetAt`), plus validation error codes. Errors never return upstream bodies/headers or exception text. Validation is HTTP 400/413/415; conflicts 409, rate/budget exhaustion 429, service/configuration failures 503. Buttons remain usable.

## Input and admission bounds

Shared Java counting: a separator satisfies `Character.isWhitespace` or `Character.isSpaceChar` (plus Unicode NEL U+0085). NBSP, figure space and narrow NBSP separate words. Apostrophes and hyphens do not. Empty input is rejected; 100 words accepted, 101 rejected. Text is also ≤8,192 UTF-8 bytes; complete JSON ≤16,384 bytes; server-constructed provider body ≤24,576 bytes. Imported/local graph files are not prompts.

Before provider spending: per-IP bucket 10/minute, burst 3; global bucket 60/minute, burst 10; ≤4 HTTP workers and 4 waiting tasks, ≤2 concurrent provider calls. IP bucket memory is bounded to 4,096 entries. Loopback bind only. `X-Real-IP` is ignored unless trusted-loopback-proxy mode is explicitly enabled; nginx must replace this header. There is no installation-token authentication fiction. Request-body/time/connection bounds also apply in nginx. Complete network response bodies are capped (client 4 KiB/12 seconds, JEV 32 KiB/8 seconds), including stalled bodies after headers. No automatic provider retry, client retry or cross-model fallback.

## Real TypeSafe adapter and verified tariff

Official sources:
- https://docs.typesafe.ai/api
- https://docs.typesafe.ai/models
- https://docs.typesafe.ai/primitives/choice
- https://docs.typesafe.ai/patterns/intent-routing

The adapter uses `POST https://api.typesafe.ai/v1/systemone`, Bearer authentication, pinned `jev-1.13.0`, `state`, and one trusted Choice question. It validates answer type, model, complete probability distribution, choice/confidence; raw usage is not treated as a billing invoice.

The model page lists USD **0.042 per million input tokens**, free output tokens, a 64k total input context and a 32k state-plus-longest-question limit. At a conservative 65,536-token ceiling, the published-rate input cost is 2,752,512 nanodollars (65,536 × 42). The accepted policy rounds this **up to 3,000,000 nanodollars = USD 0.003 per attempt**, reserving the full amount before dispatch. No estimate based on the 100-word count is used; trusted question/criteria overhead is included in the provider request.

### Explicitly accepted conditional policy

On 2026-09-28 the operator explicitly accepted a **local conservative control based on the published tariff**, rather than the original requirement to keep paid routing disabled until an absolute billable bound was proven. `billing.policy=published-tariff-conservative-v1` activates that consent; missing policy defaults to `disabled`, unknown values fail startup. The example configuration remains disabled. A key alone does not activate spending.

The local ledger refuses the next attempt when remaining capacity is below USD0.003: at most **333 attempts / USD0.999 reserved** on a day without existing or carried charges. Completed calls and errors consume their full reservations; duplicates do not dispatch again. Do not call this an exact measured bill or a provider-enforced spending limit. Tariff/account surcharges, minimum fees, taxes, rejected-request behavior and delayed billing are not comprehensively verified. This policy therefore **does not guarantee a maximum TypeSafe invoice independent of those assumptions**. The operator must monitor changes to the applicable tariff; pinned model identity alone does not freeze prices. No undocumented upstream budget/token parameter is invented.

The JEV adapter requires the exact pinned model and a nonnegative integer `usage.input_tokens` ≤65,536. Missing/malformed/out-of-bound usage or model drift halts that provider instance and writes `routing.disabled` in the real Main configuration. Review the cause before restarting/removing the kill file. Bounded input-token metadata is retained in SQLite for audit, not raw response bodies; usage metadata is not treated as a provider invoice and does not refund the conservative reservation.

The operator supplied a dedicated key in `typesafe.api`; there is no verified per-key provider cap (operator reports none is available). The local ledger cannot constrain unrelated applications sharing the account/key. All real smoke requests go through the same HTTP protocol, singleton ledger and reservation/dispatch gate; no paid test bypass or stress test.

## Ledger design

SQLite in `private/runtime/routing/budget.sqlite`, WAL + synchronous FULL + `BEGIN IMMEDIATE`. A process-held OS lock enforces a single service; multiple unrelated ledger files/hosts are **unsupported**. All admissions must use the same canonical runtime directory. Never deploy a second service or clone/delete the ledger to obtain capacity.

- Cap is **1,000,000,000 integer nanodollars = USD 1.00** per calendar day, **Europe/Paris**. Java ZoneId defines DST-safe next-midnight reset (23/25-hour days are tested).
- `requests`: ID, HMAC-SHA256 fingerprint, reserved day/units, dispatch state, bounded normalized result, optional validated input-token count and creation timestamp. No prompt body, upstream payload, graph or authorization data.
- `charges`: per-request/per-day conservative units. Atomic sum/admission cannot exceed the cap.
- Commit reservation before granting dispatch ownership. Duplicate ID+same fingerprint returns cached result or in-progress; changed payload returns conflict. Pending records after crash never cause a second dispatch.
- Reacquire an undispatched reservation after day rollover. Refuse dispatch within 30 seconds of midnight; upstream timeout is 8 seconds. Definitively undispatched reservations may be released.
- No successful-request refunds in this prototype; the full operator-accepted conservative reservation is retained. Ambiguous timeout/crash remains UNCERTAIN/DISPATCHED and conservatively consumes capacity on **every subsequent day** until authoritative reconciliation. Admission carries these charges before checking capacity. Retain previous days/records.
- Cross-boundary completion charges each affected current day conservatively. Billing timing remains incompletely verified: carrying uncertain calls is conservative local capacity protection, not an absolute proof about the provider’s invoice posting day.
- Ledger corruption, missing tables, database/lock errors and disabled/unknown billing policies and unsafe reservation errors fail closed. Client disconnection is not a refund. No automatic dispatch retries; upstream Retry-After is not used to schedule background calls.

Decision result/fingerprint retention: 30 days for definitively completed/non-dispatched records, pruned on new admission. IDs and accounting remain indefinitely to prevent historical replay; uncertain records remain for conservative reconciliation. Operator shutdown/archive policy must preserve outstanding accounting, singleton ownership and the fingerprint key. Directory mode 0700, sensitive files 0600. Runtime records are excluded from distributions.
