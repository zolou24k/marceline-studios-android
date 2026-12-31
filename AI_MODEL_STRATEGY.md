# Marceline AI Model Strategy

Updated: 2026-12-30

## Decision

Use a **task-based model router**, not one universal model. Research and writing, image generation, video generation, speech, and quality evaluation have different quality/cost/latency tradeoffs. Marceline should expose one internal interface per capability and select a provider/model behind the server-side worker.

**Hard constraint:** keep operating cost at $0 unless the owner separately approves spending. Do not enable a paid API, purchase credits, or launch a paid service by default. Free tiers can change and may restrict commercial use, volume, or automation; validate terms and live quota before connecting them.

## Capability lanes

| Lane | Primary role | Preferred approach | Fallback |
|---|---|---|---|
| Research / trend intelligence | Browse public sources, extract evidence, detect formats and hooks | Strong current reasoning model with search/tools | Search + smaller summarizer; mark uncertain claims |
| Story / scripts / titles | Original concepts, short-form scripts, scene beats, platform variants | Highest-quality instruction-following creative/reasoning model available within approved quota | Local/open-weight text model |
| Image / visual assets | Storyboards, backgrounds, thumbnail concepts, scene reference images | Best quality image model that has a verified free or approved endpoint | Open-weight model hosted on owner-controlled compute |
| Video / motion | Short clips, scene generation, visual continuity | Highest-quality video model with controllable API and verified cost/rights | Render original scenes from images, motion graphics, and licensed assets; don't label this AI video generation |
| Voice / audio | Narration, character voice, sound bed | Natural TTS with licensed voice and verified free/approved access | Android/system TTS for prototypes; not final studio-grade audio |
| QC / fact / policy review | Check factual claims, story continuity, caption readability, platform fit, rights and technical output | Independent reviewer model plus deterministic validators | Rules-based QC and human approval for uncertain/high-risk outputs |

## Candidate open/free stack to evaluate

These are candidates, not yet connected or tested in Marceline:
- Text/reasoning: choose a capable hosted free-tier or open-weight model after testing script quality, tool calling, and quota. Never hard-code a vendor/model as the only provider.
- Image: Z-Image-Turbo or FLUX.1 Schnell are open-weight options to evaluate; review model license, hardware needs, and output quality before production use.
- Video: Wan family / LTX-Video open-weight options are candidates for self-hosted compute. They are not guaranteed to run efficiently on a phone or a small server.
- Orchestration: ComfyUI is a candidate for a self-hosted visual generation graph; it is not a cloud model and needs compute and operational setup.

A free cloud API with a small daily cap is suitable for prototyping, not a guaranteed 40-video-per-day production promise. A local open model is $0 per call but still requires suitable compute, electricity, storage, and maintenance.

## Router requirements

1. Every provider adapter declares supported task, model ID/version, max input/output, timeout, retry rules, licensing notes, and estimated cost.
2. Model/provider credentials live only in server-side secret storage. Never embed API keys, service-role credentials, or provider tokens in the Android APK or repository.
3. Select the best model based on benchmarked output quality, reliability, legal usage, available quota, and $0 spend policy—not marketing claims alone.
4. Record provider/model/version and prompt-template version for each job; redact secrets and personal data from logs.
5. If quota is exhausted, fail safely or use a tested fallback. Do not silently switch to a paid model.
6. Require a structured output contract and validate output before it advances to the next pipeline stage.
7. Research must cite source URLs/date and distinguish sourced facts from creative inference. Use public material as inspiration only; do not reproduce a creator's distinctive script, character, footage, or branding.
8. Keep generated content in draft/review status until technical QC, rights checks, and launch approval gates pass.
9. Do not promise continuous autonomous generation until a persistent worker, real providers, rendering, QC, storage, and long-run monitoring are verified.

## Model bake-off before production

Build a small evaluation set covering:
- 10 trend-research briefs with source quality and freshness scoring
- 20 original hooks and short scripts across comedy, story, creator formats, and finance education (Facebook lane only)
- 10 scene/storyboard plans with continuity checks
- Image consistency, video artifact and audio intelligibility tests where providers are available

Score factuality, originality, story retention, platform fit, controllability, quality, failure rate, latency, license clarity, and cost. Promote a model only after it passes; keep an adapter-based fallback.

## Current status

This strategy document is architectural guidance. No AI provider is connected, no generation has been benchmarked, and the existing Supabase job queue does not generate media yet.
