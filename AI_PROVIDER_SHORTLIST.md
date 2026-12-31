# Marceline AI Provider Shortlist & Reliability Plan

Updated: 2026-12-30

## Goal
Choose several model providers/models that Marceline can call through secure server-side adapters, prioritizing usable output, character/scene consistency, low artifact/failure rate, predictable API behavior, and the owner's $0 spend rule. No vendor has been connected or tested in this app yet.

## Video models to test

### Quality-first hosted candidates (paid unless a verified free quota applies)
- **Seedance 2.5 / 2.0** — top performers in a third-party 2026 API test; especially reference-heavy, multi-shot scenes. Strong candidate for a high-quality benchmark, but not enabled under the $0 rule without a genuine free allowance or separate approval.
- **Google Gemini Omni 1.2 Flash** — strong quality/value in the same reported test; useful candidate for image/video reference editing, keyframes, and controllable clips. Verify actual API access, quotas, model availability, and costs directly before integration.
- **MiniMax H3 Max / H3** — candidate for cinematic generation with lower reported cost than top-tier models; test scene adherence, identity stability, motion and artifacts. Paid access still needs approval.
- **Wan 3.0** — multi-reference video and native audio candidate, potentially useful for longer single takes and character/visual continuity. Evaluate provider API plus open model route separately.
- **Kling 4.0** — candidate for keyframe-guided shots and editing; test consistency and action adherence before selection.

A third-party Runway Dev comparison reported Seedance 2.5/2.0, Gemini Omni 1.2 Flash, MiniMax H3 Max and Wan 3.0 among the stronger models tested. Scores are that publisher's test results, not Marceline's own, not a guarantee of low failure rates, and not independent universal rankings. The same page reports usage-based paid prices; do not turn on billing without owner approval.

### $0 / self-host candidate
- **Wan2.2** — open-source video model family with text-to-video and image-to-video. The official repository describes a 5B 720p/24fps model and heavier 14B variants. This requires compatible GPU compute and storage; the Android phone itself should not be assumed capable of practical studio generation. Test on Tominus only after verifying its actual GPU/RAM/storage/runtime.
- **LTX-Video** — additional open-weight model candidate for testing speed, output stability and hardware requirements; validate current repository/license/runtime before adopting.

## Multi-provider integration design
- Keep a common Marceline VideoGeneration interface and provider-specific adapters.
- Normalize prompt, duration, aspect ratio, resolution, seed, start/reference frames, negative prompt, audio option, and output metadata only where each provider supports them.
- Use capability checks rather than assume every model supports identical fields.
- Keep provider keys server-side in secret storage; Android sends authenticated job requests only.
- Track provider/model/version, input settings, latency, quota/cost, retries, and QC outcome per job. Redact credentials and personal data.
- Provider fallback order is configurable. Never silently fall back to paid services or exceed approved quotas.

## Reliability test plan
Run each candidate on the same curated prompts and references, including scenes with multiple subjects, simple physical actions, character closeups, dialogue/audio if supported, and image-to-video continuity. Score:
- prompt/action compliance
- character and wardrobe identity consistency across frames and shots
- hands/face/object artifacts and visual glitches
- temporal stability, camera movement and motion plausibility
- audio sync, intelligibility and unwanted audio
- usable-output rate (clips passing QC / attempts), retries, latency and cost
- rights/license and commercial-use terms

Use at least 30 comparable prompts per model, multiple seeds where supported, and independent blind review. Report usable-output rate and confidence/limitations instead of promising a model has few problems based on marketing. Build a fail-fast technical QC gate and a separate creative review; failed clips don't enter the finished capsule.

## Recommended route
1. Benchmark Wan2.2 on verified Tominus/cloud compute as the $0 candidate, if hardware supports it.
2. Keep provider adapters ready for hosted Seedance, Gemini Omni, MiniMax, Wan 3.0 and Kling candidates, but do not activate paid billing.
3. Select the best model per scene/task from actual tests; route continuity-sensitive shots to image/reference-driven modes and generate short scene clips rather than relying on one long generation.
4. Use deterministic assembly, captions, audio mix and QC after generation to reduce errors and improve final-video consistency.
5. Only count complete, QC-passed unique videos toward the 4,000-video capsule.

## Current status
Shortlist and test plan only. Marceline has no connected video-generation API or active generation worker yet. The exact Tominus compute profile and endpoint still need to be verified. All hosted candidates remain off until free quota or separate budget approval is confirmed.
