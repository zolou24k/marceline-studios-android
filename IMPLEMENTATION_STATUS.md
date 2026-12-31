# Marceline Studios — implementation and verification status

Updated: 2026-12-30 (latest work underway)\n\n## Persistent local production journal (new)\n- Added PersistentProductionJournal backed by Android SharedPreferences with synchronous durable writes, unique idempotency keys, job state lifecycle, oldest-first local claiming, checkpointing, bounded retries, completion/failure, and cancellation.\n- Added CI source contracts for durable journal persistence, idempotency, retry cap, checkpoints, and the safety rule that queue records never count as capsule-ready videos.\n- This is an on-device job journal/control-plane feature, not a cloud worker, provider executor, background WorkManager service, or multi-device lease system. It has not yet been exercised on a physical Android device.\n\n## New production architecture scaffolds\n- Added native StudioPluginRegistry with capability categories (research, text, image/video generation, audio, rendering, QC, storage, analytics, release), $0 default policy, sandbox/license checks, and release plugin lock. Registry slots are not connected providers and do not execute downloaded code.\n- Added ProductionPipeline stage/state contract with job idempotency key, checkpoint state records, bounded three-attempt retry policy, explicit failure states, capsule eligibility checks, and release approval gate. This is a state-machine scaffold, not a persistent backend worker.\n- Added ShotManifest for ordered storyboard shots, scene prompts, style/continuity notes, reference asset IDs, duration and aspect ratio.\n- Added VideoQualityGate for file existence/size/extension and SHA-256 checks; full ffprobe, frame/audio/subtitle, semantic continuity and duplicate checks still need backend implementation.\n- Added scripts/test_marceline_pipeline.py and wired it into Android CI before APK build.\n\n## Latest AI provider shortlist\n- Added AI_PROVIDER_SHORTLIST.md with multiple hosted and open-weight video model candidates, multi-adapter architecture, comparative test protocol and reliability metrics. Hosted models remain disabled under the $0 policy; no provider has been connected or benchmarked.\n- Tominus GPU/runtime details remain unverified, so self-hosted generation is a candidate, not an asserted capability.\n\n## Latest CI and AI model plan\n- Earlier main-branch Android Debug APK workflow passed: run 52867572815 on commit f7d65a4. More recent source changes added a local job runner, FFprobe QC, and dashboard integration; the latest CI runs are currently fixing Java compile regressions and validating these newer features. Do not treat the older green run as validation of current main.\n- Added AI_MODEL_STRATEGY.md: capability-specific model routing, provider adapters, benchmark plan, zero-spend default, server-side secrets, safe fallback behavior, and license/rights checks.\n- No generation provider has been chosen by live quality testing or connected yet; model candidates in the strategy are evaluation candidates, not promises.

## Android app
- Main dashboard, local idea list, local task queue, 40-video launch tracker, and manually entered YouTube/Facebook performance snapshots exist.
- Private local video capsule catalog added. It can import finished MP4/MOV/WebM/M4V files through Android's document picker, count assets toward a 4,000-video target, report local file sizes, and reject exact byte-identical assets using SHA-256 fingerprints. This duplicate check is committed; Android CI is currently validating it.
- The local capsule is not a 4,000-video cloud storage service. Actual cloud capacity, durable storage, and automatic video generation remain separate infrastructure work.
- Supabase cloud studio login and authenticated job enqueue client added. It embeds only the project's public publishable key; auth sessions are encrypted using Android Keystore. CI passed for the sign-in and job-queue UI commit; automatic refresh-token handling is in a newer commit awaiting CI.
- Social account connection and live posting are intentionally deferred to the final phase.

## Supabase project audit
- Existing project: Marceline Studios, active/healthy, region us-east-1.
- Existing public schema contains owner-scoped RLS tables for profiles, research sources, ideas, series, episodes, production jobs, media assets, release approvals, performance snapshots, audit events, launch milestones, and worker heartbeats.
- Existing private storage bucket: marceline-media. Per-object limit is configured at 500 MiB. This does not establish that the project has enough total quota for 4,000 completed videos.
- Existing Edge Functions: marceline-app, marceline-studios, and create-production-job.
- create-production-job authenticates the user and enqueues idempotent production jobs; it does not invoke AI or render media.
- A minute-based queue-maintenance cron currently recovers expired leases and updates a heartbeat. It explicitly does not generate AI or media.
- Supabase security/performance/health checks returned no warning-level issues in the current audit; this is not a full penetration test.

## Not yet verified/implemented
- AI provider configuration and real research/model generation.
- Persistent worker that claims and completes generation jobs.
- Visual/audio/video generation provider adapters and real MP4 rendering pipeline.
- Automated QC, episode review and safe replenishment of a 4,000-video capsule.
- Live YouTube/Facebook analytics and posting, deferred until the last phase.
- Physical-device install, UX, background restrictions, and long-running generation testing.

## Verification policy
Distinguish code committed, CI build passed, device tested, and external service tested. Do not describe a placeholder or queue row as a generated video or completed worker job. Keep spend at $0 unless separately approved.
