# BMO ↔ Marceline shared-brain integration

## Separation
Marceline remains a standalone Android application (application ID `studio.marceline.app`). It does not embed, copy, or launch BMO's Android UI. The integration is an HTTPS service client, so each app can keep its own UX and project data.

## Audit findings (GitHub source audit, 2026-12-30)
BMO repository audited: `zolou24k/stean-android`.
- Android package is `com.stean.app`; current client is a WebView shell pointed at `http://localhost:8000/`.
- Native bridge has Android speech recognition, file saving, and a Termux server-start action.
- Repository contains an `agency-backend/tests/test_api.py` test file, but the inspected tree did not contain a deployed shared-brain API implementation, service URL, API schema, or backend configuration.
- Therefore no live brain endpoint can be safely assumed or tested from repository source alone. This integration scaffold is ready for a future explicit service URL; real BMO-side API implementation and endpoint remain required.

## Marceline client added
`BmoSharedBrainClient.java`:
- Stores an explicitly entered service base URL in app-private preferences.
- Accepts HTTPS only; redirects are disabled.
- Health check calls `GET {baseUrl}/health`.
- Creator request calls `POST {baseUrl}/v1/creator/assist` with JSON:
  `{"client":"marceline-studios-android","task":"creator_assist","input":"..."}`
- Expected successful JSON response includes `{"output":"..." }`; raw JSON is returned if output is absent.
- Uses connect/read timeouts and no API key, private key, service-role secret, or endpoint is hardcoded.
- Dashboard includes a connection settings dialog and a background health-check button.

## Required BMO backend contract
Before real requests are enabled, BMO's backend must implement:
1. `GET /health` returning HTTP 200 and a small JSON health/status body.
2. `POST /v1/creator/assist` authenticated server-side, validating the client and request schema.
3. Input size limits, rate limits, safe logging (no prompts/secrets in logs), and clear error JSON.
4. Service-side provider credentials kept in server secrets, never in either Android app.
5. Explicit allowlist for creator tasks; no account actions or external publishing from this endpoint.
6. TLS/HTTPS, authorization and user consent, and usage/cost controls preserving the $0 default.

## Steps 1–6 status
1. Inspect BMO capabilities and code: completed source audit; only client/native capabilities and backend tests were found.
2. Define shared API: contract documented above.
3. Add Marceline connection layer: implemented.
4. Send requests/receive structured response: client method implemented against the contract, not yet live-tested.
5. Keep app and project data separate: preserved; only service calls cross the boundary.
6. Test and verify: static source audit done; endpoint integration and APK/device test pending BMO service deployment and a successful CI build.

## Configuration / test
In Marceline dashboard, tap **Connect to BMO shared brain**, enter the BMO HTTPS service base URL, save it, and use **Test saved URL**. Do not enter a local WebView URL or a service-role key. Until BMO exposes the API contract above, a health check will fail and brain calls are not live.

## Cost and publishing
No paid services are configured. This connection does not grant automatic social publishing or financial actions. Those remain separate, explicit approval workflows.
