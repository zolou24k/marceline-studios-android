# Progress & Finish Checklist — 100% MVP

## Current progress
Approximate overall product completion: **35–40%** based on current known code and scaffolds, not a measured metric. The dashboard and local/cloud foundations exist, but automated end-to-end creation is incomplete. Audit latest branch and CI and update this estimate honestly.

## Known incomplete / unproven
- AI research, idea, script and media-generation providers are not fully connected and verified end-to-end.
- Persistent cloud dispatcher/worker is unfinished; local Python runner is not Android WorkManager or a hosted worker.
- No verified full pipeline from research → original concept/script → assets/storyboard → render → editorial + technical QC → capsule storage → replenishment.
- Current renderer mainly consumes supplied still images; does not prove provider-generated video.
- QC is primarily technical, not comprehensive editorial review of pacing, coherence, originality, sound and audience suitability.
- Live YouTube/Facebook analytics and publishing are not connected.
- Physical Android device install/UX test is not confirmed.
- 4,000 video storage, backup, indexing and capacity limits require a realistic solution.

## Definition of 100% MVP
All agreed MVP acceptance criteria must be implemented and verified—not every future integration or infinite-scale ambition. Minimum:
- Polished, accessible, navigable Android UI with clear loading, empty, error and disconnected states.
- Persistent idea, research, series/episode, job and media-asset flows.
- Working research/generation path using configured free/open-source provider or a clearly usable local fallback.
- Persistent worker/dispatcher with lease/heartbeat, idempotency, retry/backoff, cancellation, crash recovery and observability.
- End-to-end original video creation/render from a manifest/assets, technical + editorial QC, stored/indexed and playable/exportable in Android.
- Capsule metadata, hashes, duplicate protection, capacity budgeting, integrity checks, import/export and cleanup policy.
- Honest analytics/research state; no fake connected or finished indicators.
- Unit/integration/workflow/UI tests as practical; security and dependency/license checks; end-to-end sample job.
- CI green, actual APK artifact available, setup/security docs, and clear remaining external blockers.

## Execution checklist
- [ ] Audit repo, branch, latest CI, navigation, TODOs and tests; set acceptance criteria and fresh status.
- [ ] Redesign Android UI from the attached screenshot and fix overlap/insets/scroll/layout issues.
- [ ] Test small-screen layout, accessibility, empty/loading/error/disconnected states.
- [ ] Finish durable data/job/media lifecycle and cancellation/recovery.
- [ ] Connect real free/open-source research and generation adapters; validate and document setup.
- [ ] Implement robust persistent worker/dispatcher and prove jobs survive process restart.
- [ ] Complete render, technical QC, editorial QC and storage/playback/export end-to-end.
- [ ] Finish capsule 4,000-item indexing, integrity, duplicate, capacity and lifecycle handling.
- [ ] Implement permitted public trend research and original-content learning loop.
- [ ] Analytics and posting plan in mock/sandbox mode; real linking/publishing remains opt-in.
- [ ] Run tests/security/license checks; fix all failures.
- [ ] Build APK with CI; report commit/run, tests, known limits and device-test status; deliver APK artifact.

## Work cadence
Do real implementation, not just planning. Use meaningful commits, keep CI green, fix failures promptly, and report progress without exaggerating. Paid services, live social publishing, BMO deployment/merge or account connections require separate explicit approval.