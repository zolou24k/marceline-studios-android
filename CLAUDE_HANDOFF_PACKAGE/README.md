# Claude Handoff Package

This folder gathers the handoff materials for the next developer/Claude. The full Android source is in the parent repository; do not treat this folder as a replacement for the source tree.

## Read these first
1. `PROJECT_OVERVIEW.md` — app purpose, requirements, safety/cost constraints, and current features.
2. `PROGRESS_AND_FINISH_CHECKLIST.md` — approximate current progress, gaps, and completion checklist to reach 100% MVP.
3. `UI_REDESIGN_BRIEF.md` — screenshot critique and Marceline-inspired studio redesign direction.
4. `../CLAUDE_HANDOFF.md` — detailed technical handoff and implementation sequence.
5. `../IMPLEMENTATION_STATUS.md` and `../BUILD_STATUS.md` — existing status/build notes; verify their freshness against latest CI.

## Existing technical documents in the repository
- `../README.md` — project setup/overview
- `../AI_MODEL_STRATEGY.md` — model strategy
- `../AI_PROVIDER_SHORTLIST.md` — provider options/shortlist
- `../GENERATION_PIPELINE.md` — generation architecture
- `../OPEN_SOURCE_VIDEO_STUDIO_RESEARCH.md` — open-source project research
- `../OPEN_SOURCE_PLUGIN_ADOPTION.md` — plugin adoption notes
- `../BMO_INTEGRATION.md` — optional future integration boundaries
- `../PUBLISHING_SCHEDULE.md` — future posting cadence
- `../schemas/` — schema definitions
- `../workers/` — local worker and renderer implementation
- `../scripts/` — tests and helper scripts
- `../app/` — Android application source
- `../.github/workflows/` — CI and APK build workflow

## Claude prompt
The copy-paste prompt is separately stored at repository root as `CLAUDE_PROMPT.md`. The current UI screenshot should also be attached directly to Claude as a visual reference.

## Important
Audit the repository and current Actions runs yourself. This folder summarizes the handoff but does not guarantee that every documented feature is complete, that the latest APK is device-tested, or that the project is already 100% finished.