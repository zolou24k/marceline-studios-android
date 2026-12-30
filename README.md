# Marceline Studios — Android

A standalone, phone-first creator studio app. This repository is independent from BMO.

## Current foundation
- Native Android shell with a dark creator-studio dashboard
- Buildable debug APK via GitHub Actions on pushes and manual dispatch
- Clear separation between UI, configuration, and future production services
- No paid APIs, publishing integrations, or secret credentials bundled

## Build
Open this project in Android Studio, or run `gradle :app:assembleDebug` with a compatible Android SDK installed.

GitHub Actions produces a debug APK artifact after a successful build. It is not a signed Play Store release.

## BMO integration\nSee [BMO_INTEGRATION.md](BMO_INTEGRATION.md) for the shared-brain client, API contract, source audit, and connection test steps. Marceline remains a separate Android app.\n\n## Planned modules
Research & trends • Idea/script desk • Production queue • Asset library • Quality review • Launch tracker • Analytics • Scheduled publishing and performance-learning loop

## Publishing schedule (target)
See [PUBLISHING_SCHEDULE.md](PUBLISHING_SCHEDULE.md) for the requested two-window, 40-post daily plan and the 4,000-video replenishment target. This is a product requirement; automatic publishing, platform OAuth, and the persistent refill worker are not implemented or verified yet.

## Safety / cost boundaries
- Keep all provider keys and private credentials out of source and APKs.
- AI/media generation must respect a $0 spending lock and explicit provider configuration.
- Scheduled auto-publishing is a user-approved target, but platform OAuth, backend scheduling, and live posting still need implementation and tests.
- The creator character/likeness feature remains disabled pending the milestone and user-provided reference/approval.
