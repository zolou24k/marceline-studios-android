# Open-Source Studio Patterns & Plugin Adoption Roadmap

Research snapshot: 2026-12-30. This document turns the initial repository survey into an implementation plan. It does not claim every upstream project is production-ready or that its code has been copied into Marceline. Upstream source, exact license, dependency health, security, runtime fit, and test evidence must be checked before code reuse.

## Additional projects/patterns to inspect

- [thecoldblooded/openmontage](https://github.com/thecoldblooded/openmontage) — agent-first stage manifests, skill packs, tool registry, schemas, checkpoints, review and evaluation harness. Its current repository description reports many tools and pipelines; feature counts are not proof of quality. Use its manifest/skill/plugin concepts as design inspiration, not as an unchecked wholesale import.
- [seme-org/open-director](https://github.com/seme-org/open-director) — Docker-oriented multi-agent video director with research, script, art direction, storyboard, character/location, voice, music and media roles; useful for agent responsibility boundaries and batch mode.
- [zh683/narrascape](https://github.com/zh683/narrascape) — production graph, director contracts, shot-level continuity assertions, timeline, multi-take selection, semantic QA and rework loop. Its project states supervised beta; treat as experimental until independently validated.
- [LudwigKienle/ai-video-production-editor](https://github.com/LudwigKienle/ai-video-production-editor) — local project assets, model-per-shot routing, timeline/post-production and GitHub plugin packs; desktop-heavy, so adapt backend concepts rather than assume it can run on Android.
- [Zulgo/video-generation-automation](https://github.com/Zulgo/video-generation-automation) — staged research/script/voice/visuals/subtitles/Remotion/QA/publishing workflow; useful integration and automated review patterns.
- [AgenticsWorld/VideoAgents](https://github.com/AgenticsWorld/VideoAgents) — local workflow, provider credentials, checkpoints and review gates; its full-auto mode can run shell commands, so never grant that level of tool access to an untrusted or unbounded agent.

## Marceline plugin design

Plugins should be modular capabilities behind a stable contract, not arbitrary repositories allowed to run anything. Categories:

1. Research connectors — public web/source discovery, trend summaries, comment/topic extraction. Store source URL, access date, concise findings and originality notes.
2. Text/creative models — ideas, scripts, shot plans, rewrite/continuity critique. Each adapter declares context limits, structured-output support, latency, policy and cost/quota.
3. Image generation — reference frames, storyboards, thumbnails, props/backgrounds. Declare image dimensions, seed/control support, license/rights metadata and resource needs.
4. Video generation — text/image/reference-to-video, clip duration, frame rate, aspect ratio, audio, async jobs, continuation/last-frame support and model version.
5. Audio — narration/TTS, music, sound effects, mixing and loudness. Declare voice rights/consent, format and output requirements.
6. Editing/rendering — FFmpeg/Remotion or equivalent composition tools, transitions, captions, overlays, aspect-ratio presets and export profiles.
7. Analysis/QC — ffprobe media inspection, sampled-frame checks, duplicate detection, subtitle validation, audio checks, visual continuity and story coverage.
8. Storage/transport — local capsule, approved remote object storage, checksums, resumable uploads and retention controls.
9. Analytics — manually imported or later approved platform performance metrics, trend learning and winner/format experiments.
10. Release integrations — YouTube/Facebook only as a later, explicitly approved phase; account linking and publishing remain disabled until launch readiness and user approval.

## Plugin contract (proposed)

Each plugin package provides:

- `plugin.json`: stable ID/version, type, entry point, supported stages, capabilities, declared permissions, runtime and license metadata.
- A typed input/output schema; no unvalidated free-form payloads between stages.
- Health check, capability discovery, timeout, cancellation, idempotency and structured error reporting.
- Resource/cost declaration and a hard policy gate. `$0` mode rejects paid calls unless user changes the policy separately.
- Secret references only; credentials are stored in approved server-side secret storage or a secure user-controlled provider connection, never hardcoded in APK/repo/logs.
- Sandboxed execution where practical, least-privilege file/network access, output path validation, content-size limits and audit logs.
- Version pinning, checksum/signature where available, license review, dependency scan and rollback/uninstall.
- Offline/mock adapter for CI so tests do not call external providers or spend money.

## Architecture to implement

`Research -> Idea/Format -> Script -> Director Contract -> Storyboard -> Shot Manifest -> Provider Router -> Shot Jobs -> Take Selection -> Timeline/Assembly -> QC -> Capsule -> Release Queue`

Cross-cutting services:

- Plugin registry and compatibility resolver.
- Budget/permission gate, default deny for paid or publish actions.
- Durable job queue, leases, retries, idempotency, checkpoints and recovery.
- Asset registry with provenance, checksums, license/consent flags and generation metadata.
- Quality evaluation and rework loop; failed outputs stay outside the finished-video count.
- Audit trail, user approval checkpoints, launch milestone and platform-release gate.

## Implementation phases

### A. Inspect upstream, don't just clone

For every candidate: inspect actual source tree, license file, recent activity/releases, issues, CI/tests, install instructions, security/dependency alerts, provider requirements, hardware needs, sample output and data/secret handling. Make a comparison sheet with `reuse`, `adapt`, `plugin`, `inspiration only`, or `reject` decision and rationale.

### B. Build Marceline-native interfaces

Create plugin metadata/schema, provider capability interface, job contract, artifact provenance and mock adapters. Keep the Android app as control plane; generation/rendering should run on a capable approved backend, not assume the phone can host large video models.

### C. Production engine

Implement persisted stage state, shot manifest, continuity references, model routing, bounded retry/fallback, take selection, render composition and deterministic QC. Every stage must produce verifiable artifacts and recover after interruption.

### D. Evaluation

Run a reproducible test set across approved backends. Record output usable rate, instruction/story adherence, temporal/character consistency, artifacts, audio/subtitle quality, render success, time, retry count and actual cost/resource use. Report uncertainty and sample size. Do not call a model flawless based on demos or stars.

### E. Capsule & replenishment

Only complete, unique, QC-passed finished videos qualify. Import/generation must have checksum, duration, render metadata, quality status and storage location. Queue replenishment only after actual accepted posts/production milestones per existing plan; no placeholder job counts as a video.

### F. Phone installation

Cloud CI builds a signed/debug-appropriate APK artifact; verify checksums and build logs; install on Android; test sign-in, offline queue, import/storage, crash recovery, permissions, and backend connection. Device testing is a distinct gate from CI success.

### G. YouTube/Facebook connection — final phase

Only after production pipeline, capsule, quality and phone tests pass: review platform API requirements and content/account permissions, connect accounts through official OAuth with minimal scopes, test private/unlisted or draft workflows if supported, verify scheduled posting and analytics, and require explicit approval before public publishing. Facebook content strategy remains financial literacy/banking/investing education for its intended older audience; YouTube remains broad creator content. No age or eligibility bypass.

## Known constraints

- Android phone is the current user device; no assumption of local GPU/video model capacity.
- Tominus backend GPU/runtime/storage details remain unverified.
- Supabase free tier previously documented is not sufficient for a 4,000-video media capsule.
- Paid APIs/services are disabled under the $0 rule.
- No real AI generation, automated render/QC or live social publishing should be claimed until implemented and tested.
- Upstream licenses can differ by code, model weights, assets and dependencies. A permissive repository code license does not automatically grant commercial use rights for model weights, generated assets, voices or data.
