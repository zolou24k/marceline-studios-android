# Marceline Studios — Project Overview

## Product vision
A standalone, phone-first Android creator studio that researches public creator trends and UGC formats, develops original ideas/scripts/storyboards, manages production, renders and quality-checks finished videos, stores/catalogs assets, and learns from performance. It should feel like a creative home studio, not a generic dashboard. Optional future BMO integration is allowed, but Marceline must work independently.

## Repo / build
- Repository: https://github.com/zolou24k/marceline-studios-android
- Android package: `studio.marceline.app`
- Phone-first owner workflow; GitHub Actions should build an installable APK artifact.
- Current estimate from handoff: about 35–40% overall, approximate and not measured. Reassess after code audit.

## Existing components (verify in source)
- Native Android command-center dashboard, idea/task queue, launch tracker, local channel metrics, production journal.
- Finished-video capsule import/catalog, private app storage, 4,000-video target, SHA-256 duplicate detection.
- Supabase auth/session and authenticated production-job enqueue scaffold.
- Production pipeline, shot manifest, quality gate and plugin registry/schema foundations.
- Python SQLite local worker, idempotency, guarded state transitions, retries and supplied-still-image FFmpeg rendering with FFprobe checks.
- GitHub Actions tests, Android debug APK build and artifact upload.

## Product/content rules
- Research public trends, hooks, storytelling, pacing, engagement and UGC formats; make original content, do not copy creators' scripts, footage, characters or signature expression.
- YouTube creator strategy is its own track. Facebook content is specifically money/investing/banking ideas and financial education for an older audience; don't generalize this theme to other platforms.
- Future goal: 40 daily posts, 20 YouTube + 20 Facebook, split 10/platform at 9:00 AM ET and 10/platform at 2:30 PM ET. Treat as a target, not permission to auto-publish now.
- Social account connection and live publishing are late-phase, opt-in features. Never connect or publish without separate explicit approval.

## Constraints
- $0 spend unless owner separately approves costs.
- Never put service-role keys or private provider secrets in APK/client code.
- 4,000-video storage capacity needs a realistic storage design; current Supabase free storage/upload limits are inadequate for that scale.
- Tominus GPU/runtime capability is not verified; do not assume it can host generation models.
- Clearly label what is implemented, CI-tested, device-tested and externally tested. A green CI APK build is not physical phone validation.
- Keep platform age/account eligibility rules; no payout/age-gate bypasses.