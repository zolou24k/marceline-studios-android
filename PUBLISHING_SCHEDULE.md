# Marceline Studios — Publishing Schedule & Replenishment

Status: **specified requirement; scheduler, publishing integrations, and refill worker are not yet implemented or live-tested.**

## Daily publishing plan

Timezone: America/New_York (Eastern Time), using local time and daylight-saving changes.

| Window | YouTube | Facebook | Total |
|---|---:|---:|---:|
| 9:00 a.m. | 10 videos | 10 videos | 20 |
| 2:30 p.m. | 10 videos | 10 videos | 20 |
| Daily | 20 | 20 | 40 |

Facebook's batch is reserved for the separate money, investment, banking, and financial-education content strategy. YouTube content remains its own broader creator strategy.

The scheduler should dispatch items from each batch in a controlled, platform-compliant way rather than blindly retrying or flooding an account. If an API limit, account restriction, upload failure, or platform policy blocks a post, pause/retry safely and log it instead of trying to bypass the limit. Keep per-platform schedules, upload state, and duplicate prevention.

## 4,000-video ready pool

- Maintain a target inventory of up to **4,000 finished, quality-reviewed, rights-checked videos** in private storage / the production library.
- Publish a total of **40 videos per daily cycle** (20 YouTube + 20 Facebook).
- When 40 videos have successfully been published across the platforms, enqueue production of **40 replacement videos** to replenish the ready pool toward its 4,000-item target.
- Refill work should run outside the two publishing windows and whenever worker capacity is available; publishing must not wait for the refill to finish.
- Do not count failed, rejected, duplicate, or merely scheduled uploads as published. Reconcile successful posts with the inventory before replenishing.
- Keep a rolling buffer; if the pool falls below a safe threshold, pause new publishing rather than post unfinished or unreviewed assets.

## Required worker cycle

1. Check schedule, platform connection, account status, and ready inventory.
2. Select the next 10 eligible videos per platform for the window.
3. Upload/publish with platform API compliance, idempotency, and retry limits.
4. Record each post's platform ID, URL, timestamp, and content/asset ID.
5. Reconcile successful publications; after each 40 successful posts, queue 40 replacement productions.
6. Collect available views, watch time/retention, likes, comments, and other platform metrics on a recurring cadence.
7. Learn from strong and weak results; generate new original ideas and improvement briefs. Do not automatically re-upload failed/underperforming videos as duplicates.
8. Run production, quality review, storage, and replenishment jobs between publishing windows and overnight.

## Dependencies before live automation

- Authorized YouTube and Facebook OAuth/API access and verified posting permissions.
- Persistent cloud worker, durable queue, schedule/timezone support, job recovery, logs, and alerting.
- Storage and metadata for the 4,000-video pool.
- Actual generation/edit/render providers with explicit cost controls; current project has a $0 spend lock.
- Analytics access and platform policy/eligibility checks.
- End-to-end tests with draft/private or test uploads before enabling public scheduled posts.
