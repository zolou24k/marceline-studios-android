# Open-Source AI Video Studio Research

Research snapshot: 2026-12-30. This is an architecture and capability review, not a claim that these projects or their outputs have been independently benchmarked by Marceline. Repository code, licenses, dependencies, security, hardware needs, and reproducibility must be reviewed before adopting code.

## Repositories reviewed

- [HKUDS/ViMax](https://github.com/HKUDS/ViMax) — agentic filmmaking framing with director, screenwriter, producer, and generator roles; large community signal (stars/forks are not a quality guarantee). MIT license shown in repository metadata.
- [ThinkFlowLab/OpenDirector](https://github.com/ThinkFlowLab/OpenDirector) — multi-model creative workflow, storyboard/shot generation, editable timeline, local and hosted model connections, CLI and shared project host. Apache-2.0 shown in repository metadata.
- [OpenX-Inc/flow](https://github.com/OpenX-Inc/flow) — autonomous topic-to-script-to-scene-to-assembly pipeline; scene chaining with last-frame conditioning; provider abstractions; benchmark claims and hosted costs need independent reproduction. MIT license shown.
- [digitalsamba/agent-video-toolkit](https://github.com/digitalsamba/agent-video-toolkit) — agent-facing toolkit for script, voice, images/video, templates and checked MP4 rendering; supports several coding-agent workflows. Review its source/license/dependency and its experimental video-job claims before adoption.
- [kilingzhang/openmontage](https://github.com/kilingzhang/openmontage) — manifest-driven staged production, tool/provider scoring, reviewer gate, resumable JSON checkpoints, decision logs, pre-render validation and post-render ffprobe/frame/audio review. Repository content describes this architecture; it is not a guarantee of flawless output.
- [benjiyaya/Calliope](https://github.com/benjiyaya/Calliope) — local-first ComfyUI/FastAPI/SvelteKit pipeline with project-scoped agents and permissions, database-verified operations, render queue and human review cards.
- [AgenticsWorld/VideoAgents](https://github.com/AgenticsWorld/VideoAgents) — multi-agent production workflow, configurable provider services, project checkpoints and review controls; inspect autonomy/security defaults before use.
- [Wan-Video/Wan2.2](https://github.com/Wan-Video/Wan2.2) — open video model and inference implementation; substantial GPU requirements, so it is a backend candidate only if Tominus or another approved runtime actually supports it.

## Strong patterns to adapt (not blindly copy)

1. **Stage-based production with explicit contracts:** research → concept → script → storyboard → shot prompts → generation → assembly → QC → capsule. Each stage writes typed, versioned artifacts and can resume safely.
2. **Provider capability registry:** model adapters declare text/image/video/audio support, clip limits, aspect ratios, reference inputs, async-job behavior, and estimated resource needs. Select only compatible providers.
3. **Multi-model routing and safe fallback:** route by task and measured quality; retry transient failures with bounded backoff; only switch provider if enabled and within the user's budget policy. Never silently invoke paid APIs.
4. **Storyboard and shot-level generation:** make shorter scenes separately, keep visual references and continuity notes, use last-frame/reference conditioning when supported, then assemble. Track each shot's prompt, provider, output and review status.
5. **Durable job queue and resumable checkpoints:** idempotency keys, attempt counts, leases, heartbeats, structured errors, checkpointed intermediate assets, and recovery after process restart.
6. **Automated pre/post-render QC:** verify actual media exists; inspect duration, frame size/rate, codec, audio presence/loudness, blank/frozen frames, subtitle bounds, prompt/story coverage, scene continuity and rights metadata. Reject incomplete, placeholder, duplicate or failed assets.
7. **Quality scoring plus retry/edit loop:** assess outputs with deterministic checks and sampled-frame/audio review; record failure categories and prompt/provider revisions. No score is treated as proof of flawless output.
8. **Template-driven finishing:** combine generated shots with narration, captions, music, transitions, sound design and consistent branding using FFmpeg or a render framework; use templates appropriate to each format rather than one generic slideshow.
9. **Research-to-originality guardrail:** study public trends and structures, then create fresh scripts, premises, characters, visual assets and wording. Don't copy another creator's distinctive script, character, footage, brand or exact edit sequence.
10. **Security and consent boundaries:** keep API secrets server-side; isolate providers; validate agent tool permissions; log actions; require explicit user approval for publishing/account linking; never use leaked credentials, rate-limit bypasses or unauthorized access.
11. **Human-review option and approval gates:** maintain review cards/preview states and clear approvals even if future automation can run unattended. Launch milestones and publishing approvals remain separate gates.
12. **Real benchmark evidence:** run standardized prompt suites on approved backends and report usable-output rate, instruction adherence, consistency, artifacts, latency, retries, and cost/resource usage. Repository stars, marketing, or claimed benchmark results alone do not establish reliability.

## Marceline implementation order

- Add provider-neutral request/result/capability contracts and a disabled-by-default adapter registry.
- Implement a resumable, idempotent production job state machine and persisted stage outputs.
- Add storyboard/shot manifest and continuity-reference fields.
- Add deterministic media inspection and QC gates; only QC-passed complete outputs may enter the capsule count.
- Add a benchmark harness that stores model/version, prompt, settings, output metadata, QC findings and human usability score.
- Connect a real provider only after runtime, license, hardware, free quota/cost, secret storage and user's $0 rule are verified. Paid routes remain off unless separately approved.
- Validate Tominus capabilities rather than assume it has a GPU, persistent storage, or compatible model runtime.
- Keep social account linking/live publishing as the final phase and do not enable it automatically.

## Research limitations

This is a focused initial survey, not literally every GitHub account/repository. GitHub is too large and constantly changing for exhaustive coverage. The next pass should inspect actual source trees, recent commits, issues, tests, releases, licenses, dependency health, install instructions, sample outputs and hardware requirements, then prototype only the strongest reusable patterns in Marceline's own code.