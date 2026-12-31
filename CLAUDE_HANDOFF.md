# Claude Code Handoff — Marceline Studios Android

**Goal: take this app from its current state to a fully finished, tested 100% MVP.** This handoff is the source-of-truth starting brief. Work directly in the repository, inspect the real code and CI, and do not treat this document's summary as a substitute for verification.

## Repository
- GitHub: https://github.com/zolou24k/marceline-studios-android
- Android package: `studio.marceline.app`
- Phone-first Android app; owner primarily works from an Android phone, so use GitHub Actions/cloud CI to produce installable APKs.
- User is handing implementation to Claude and wants you to take it all the way to 100%, not stop at the old 80% milestone.

## Progress estimate (honest, approximate)
**Current overall product completion: roughly 35–40%, not a measured metric.** The dashboard and several local/cloud scaffolds exist, and CI has been passing for recent code changes. But the central promise—automatically research, create, render, quality-check, store and manage finished videos—is not end-to-end complete. Reassess this estimate after auditing the repo and defining acceptance tests. Do not inflate progress based on documentation or a green APK build alone.

## What exists now (verify in code)
- Native Android creator command-center dashboard, idea/task queue, launch tracker, local channel metrics and production journal.
- Storage capsule import/catalog for finished MP4/MOV/WebM/M4V videos, private app storage, 4,000-video target, SHA-256 duplicate detection.
- Supabase sign-in/sign-up/session refresh scaffold; Android Keystore AES-GCM session handling; authenticated enqueue endpoint scaffold.
- Production pipeline, shot manifest, quality gate and plugin schema/registry foundations.
- Python local SQLite job runner with idempotency protection, guarded state transitions, retries, and still-image-to-MP4 rendering via FFmpeg/FFprobe.
- GitHub Actions workflow runs source/pipeline/worker tests, builds Android debug APK and uploads artifact.
- Recent green build: https://github.com/zolou24k/marceline-studios-android/actions/runs/52886733418 (check for newer runs before relying on this link/status).

## Important gaps — do not pretend these are complete
- Real AI research/idea/script generation providers are not connected and benchmarked end-to-end.
- Persistent cloud production worker/dispatcher is not finished; local Python runner is not Android WorkManager or a hosted service.
- No complete automated pipeline from research → original concept/script → storyboard/assets → render → editorial + technical QC → capsule storage → replenishment/analytics.
- Renderer currently works with supplied still-image assets; it does not prove a provider can create video content.
- QC is mainly technical, not robust editorial review for pacing, coherence, originality, sound, or audience suitability.
- Live YouTube/Facebook analytics and publishing are not connected. Publishing/social account linking is intentionally a late phase and must not happen without explicit user approval.
- No physical-device install/UX validation confirmed. CI APK build is not the same as testing on a phone.
- Supabase free storage/upload limits are not adequate for a 4,000 finished-video library. Evaluate free/local/approved storage options; no paid services without approval.
- Never place service-role keys, provider secrets, or private credentials inside the APK. Keep spend at $0 unless owner explicitly authorizes a cost.
- Tominus GPU/runtime capability is unconfirmed; do not assume it can host models.

## Product requirements / operating rules
- Build a genuinely usable independent creator studio; optional future BMO integration, but not dependent on BMO to work.
- Creator research should study public trends, formats, hooks, storytelling, pacing, audience engagement and UGC-style ads, then generate original work—not copy protected scripts, footage, characters, or a creator's signature expression.
- YouTube creator strategy is its own track. Facebook is specifically for money/investing/banking ideas and financial education aimed at an older audience; do not spread that theme to other platforms by default.
- Long-term target: 40 posts/day total, 20 YouTube + 20 Facebook, in two batches: 10 per platform at 9:00 AM ET and 10 per platform at 2:30 PM ET. Treat this as a future target; implement safe scheduling, approval, rate/eligibility checks and gradual validation before enabling volume.
- Maintain the 4,000 finished-video capsule target, with dedupe, metadata, integrity checks, lifecycle/retention rules and clear storage capacity warnings.
- Social account connection and actual publishing are last-phase features. Never publish or connect accounts without separate explicit authorization.
- Keep age/account eligibility and platform rules intact; no bypasses for payouts or age-restricted features.

## UI redesign prompt — use the uploaded screenshot as the current-state reference
The current screen is a long stack of giant lavender buttons on a near-black background. It feels like a rough settings menu, not a living creator studio. Header/logo text appears overlapped/clipped, content is cramped vertically, buttons are repetitive, and there is no clear visual hierarchy or personality. Redesign the whole app, not just recolor the buttons.

**Creative direction:** Marceline-inspired cozy vampire-house / Adventure Time atmosphere, while using original artwork and original UI assets rather than copying copyrighted character art or exact show assets. Make it feel like entering a creative home studio at night: dark plum/charcoal surfaces, moonlit indigo, restrained electric-lavender accents, small crimson/wine highlights, warm candle/amp glow, subtle bats/moon/music motifs, playful spooky charm, guitar/music-room energy, soft atmospheric gradients and carefully used texture. Personality should be cool, mischievous, welcoming, musical and creator-focused—not generic SaaS and not a cluttered Halloween screen.

Design ideas:
- A memorable original Marceline Studios wordmark/mascot treatment; avoid overlapping status bar and logo. Respect Android status/navigation insets and edge-to-edge layout.
- Home screen as an atmospheric studio room with a compact top identity/header, one prominent “Create” action, a clear current-production/queue card, and smaller grouped destinations for Ideas, Research, Capsule, Launches, Analytics and Cloud.
- Use cards, icons, compact status chips, progress indicators and section grouping; eliminate the wall of identical full-width buttons.
- Include friendly empty states, realistic loading/error states, disabled/not-connected explanations, accessible contrast and readable typography.
- Add motion/animation only if smooth, lightweight and respectful of battery/performance. Keep phone-first responsive layout and test small screens.
- The screenshot's current app state and exact labels are useful for understanding feature inventory, but improve wording and information architecture where needed.

## Finish-to-100% execution plan
1. Audit repository, current branch, latest CI, TODOs, test coverage and app navigation. Produce a concise checklist with acceptance criteria; then immediately start implementing rather than stopping at planning.
2. Complete the UI redesign and fix all layout/inset/overlap issues. Add screen-level tests where practical and build/install smoke verification.
3. Define durable data contracts and complete idea/research/series/episode/production-job/media-asset lifecycle, error states, retries, cancellation and recovery.
4. Implement actual free/open-source research and generation adapters behind provider interfaces; document limits and require configuration without leaking secrets. Keep $0 cost.
5. Implement a reliable worker/dispatcher with persistent queue, lease/heartbeat, idempotency, retry/backoff, observability and crash recovery. Prove a job survives restart.
6. Build an end-to-end MVP that produces an original video from a manifest/assets, renders, runs technical and editorial QC, stores it, indexes it and makes it playable/exportable in Android. Clearly label provider-generated vs supplied assets.
7. Improve capsule management: 4,000-item indexing, hashes, metadata, storage budgeting, integrity checks, duplicate rejection, import/export, cleanup policy and robust failure handling.
8. Add research trend ingestion and creator-learning loop using permitted public sources; avoid scraping restricted/private content or copying protected material.
9. Add analytics ingestion and scheduled-post planning in a sandbox/mock mode first. Real account linking/publishing remains opt-in and final phase.
10. Establish a test pyramid: unit tests, integration tests, workflow tests, Android UI/instrumentation where available, security checks, dependency/license audit, and end-to-end sample job. Fix all failures and document anything untestable.
11. Produce an installable APK via GitHub Actions, link the actual artifact, and provide install notes. Report exact commit, workflow run, test results, known limitations and what “100% MVP” means.

## Definition of 100% MVP
100% means every agreed MVP acceptance criterion is implemented and tested—not that every future platform integration or infinite scale goal is magically complete. At minimum: polished navigable Android UI; persistent idea/job/data flows; real configured research/generation path or explicitly working local fallback; reliable worker; original render pipeline; technical + editorial QC; capsule storage/index/playback/export; crash/retry recovery; honest analytics/research state; CI tests green; APK artifact available; setup/security docs; no false “connected” states. External services that require approval or unavailable free infrastructure must be clearly called out as blockers, not marked complete.

## Working style
- Make progress in small meaningful commits and keep CI green; fix red builds promptly.
- Inspect actual code before changing it; don't create pretend implementations or success screens.
- Be candid about percent complete, blockers and whether a feature is implemented, CI-tested, device-tested or externally verified.
- Do not stop after a roadmap. Execute through the acceptance checklist and deliver the final APK.
- No merging/deploying to BMO, no live social publishing, and no paid API/service without explicit separate approval.
