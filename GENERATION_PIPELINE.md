# Marceline Generation Pipeline Contract

This document defines the production-worker contract before any AI provider is wired in. It prevents the Android app's queued task from being mistaken for completed creative work.

## Pipeline stages

1. **Research brief** — collect publicly accessible source URLs, publish/update dates, format patterns, audience signals, and evidence snippets. Output separates verified facts from interpretation and creative opportunity.
2. **Concept selection** — create original concepts with premise, hook, audience, format, platform lane, novelty check, and source inspiration references. Never clone another creator's distinctive script, branding, character, or footage.
3. **Script package** — produce a timed script, narration, shot/scene list, caption text, on-screen text, sound notes, and a platform-specific metadata draft. YouTube uses its broad creator strategy; Facebook is only money/banking/investment/financial education for the older-audience lane.
4. **Storyboard / asset plan** — define scene references, visual consistency constraints, generated asset requirements, and source/license requirements.
5. **Generation** — invoke the task router's approved image/video/voice adapters. Record model ID/version and provider job IDs. Secrets stay server-side.
6. **Assembly** — compose source/generated clips, narration, captions, music/sound with FFmpeg or a verified rendering service; normalize orientation, dimensions, frame rate, audio, and duration to the target platform spec.
7. **Technical QC** — verify file opens, codec/container, duration, dimensions, audio track/levels, captions, black frames, failed-generation artifacts, and file integrity.
8. **Creative / rights QC** — evaluate hook clarity, pacing, story continuity, factual accuracy, originality, audience fit, visible artifacts, and asset licensing. Uncertain or failed checks go to review, never auto-publish.
9. **Capsule admission** — only complete, QC-passed final files count toward the 4,000 finished-video pool. Drafts, jobs, rejects, scheduled posts, and duplicates do not count. Deduplicate by content hash plus perceptual similarity where available.
10. **Publishing handoff** — create a release-ready record only. Social account linking and live publishing remain deferred to the owner's final phase.

## Job envelope

Each job should carry:
- job_id, idempotency_key, owner_id, job_type, created_at
- pipeline_stage, attempt, lease_until, heartbeat_at
- payload with brief, target format, platform lane, constraints, and approved asset references
- provider_trace with provider/model/version, external task ID, retry-safe metadata, and redacted cost/quota record
- result with structured stage output, artifact IDs, validation summary, and source references
- status: queued, leased, running, review_required, succeeded, failed, or canceled

## Worker reliability

- Claim jobs with a database transaction/lease; never allow two workers to process the same lease concurrently.
- Use idempotency at every external submission and final artifact write.
- Heartbeat while work is active; renew leases before expiry.
- Retry only transient errors with bounded exponential backoff. Permanent invalid prompts, license errors, quota denial, or malformed outputs go to review/failure.
- Persist stage outputs and artifacts incrementally so a retry resumes from the last valid stage.
- Track queue depth, oldest job, success/failure rate, provider latency, quota, storage usage, and worker heartbeat.
- Alert or pause safely if quota, storage, or QC limits are reached. No silent paid fallback.
- Do not publish autonomously until account linking, platform eligibility, rights review, and explicit launch gates are completed.

## Implementation status

Contract only. No persistent AI worker, provider adapter, media renderer, or automated QC has been implemented or validated yet.
