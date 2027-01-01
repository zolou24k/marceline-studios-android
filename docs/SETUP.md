# Owner setup

Do these once, in order. Never commit keys or passwords; this repository is public.

## 1. Signing key (needed for updates and YouTube)
On GitHub: Settings > Secrets and variables > Actions > New repository secret. Add
`MARCELINE_KEYSTORE_BASE64` and `MARCELINE_KEYSTORE_PASSWORD` from your private key file.
Then: Actions > Android Debug APK > Run workflow. Download `marceline-studios-debug-apk` from that run.

If an older build is installed, uninstall it first (this erases its saved data). Later builds signed with the same key install over it.

## 2. YouTube (in console.cloud.google.com, in your existing project)
1. APIs & Services > Library: enable **YouTube Data API v3**.
2. Google Auth Platform > Audience: while in "Testing", add your Gmail address under Test users.
3. Google Auth Platform > Clients > Create client > type **Android**.
   Package name `studio.marceline.app`, SHA-1 from your key file.
   A web or desktop client will not work for the app.
4. In the app: Setup > Connect YouTube > choose visibility > Connect account.

No client secret or API key goes into the app.

## 3. Cloudflare AI (pictures and script)
1. Sign in at dash.cloudflare.com (a free account works).
2. Open Workers AI > Use REST API. Create a Workers AI API token and copy it, and copy the Account ID.
3. In the app: Setup > Cloudflare setup > paste both > Save & test.

The free plan has a daily allowance. Each video uses one picture per scene plus the script, so expect very
roughly 15 videos a day before it runs out (an estimate, not measured). After that, videos fall back to drawn
backgrounds and the library says why.

## AI writer (only if you want a different one)
- **Own key:** AI writer setup. Base URL, model name and key of any OpenAI-compatible service.
- **BMO:** start BMO's backend with `BMO_AGENCY_API_TOKEN` set and a text provider configured, then Connect to BMO.

If the test says 401, the token is wrong for the account: use the Workers AI token (not the Global API Key),
copy all of it, and take the Account ID from the same page.

## Free sources and switching
Pictures: Cloudflare, then AI Horde, then drawn art. AI Horde needs no account; volunteers' computers make the
pictures, so it can be slow, and each of their models has its own licence. Writing: your own provider, Cloudflare,
then BMO. A source that fails or runs out rests and the next takes over.

Moving opening (optional): create a free API key at open.bigmodel.cn and add it under Setup > Free video key.
Signing up may not be possible from every country. Untested with a real key.

## Animation (optional, costs money)
1. Sign in at fal.ai, add a small amount of prepaid credit (leave auto top-up off), and create an API key.
2. In the app: Setup > Animation setup > paste the key and set the monthly limit (default $6.50).

Only the opening of each video is animated: MiniMax H3 Max at 480p, listed at $0.05 a second, so 5 seconds is
$0.25 and $6.50 is about 26 videos. Check the price on fal.ai before adding money; the app's limit is counted
from that listed price. Untested with a real key: try one video and compare with your fal.ai balance.

## Research
The Research screen reads titles (not videos) from BMO's discovery feeds and from YouTube, then the AI writer
notes hook techniques. For BMO's video and community feeds, set `BMO_RESEARCH_FEED_URLS` on its backend.

## 4. Voice
The app uses the phone's text-to-speech (Android settings > Text-to-speech output).

## 5. Facebook Page
Posting goes to a Page, not a personal profile.
1. At developers.facebook.com create an app, then open Tools > Graph API Explorer and select it.
2. Add the permissions `pages_show_list`, `pages_read_engagement`, `pages_manage_posts` and `publish_video`, and generate a user token.
3. Exchange it for a long-lived token (Access Token Debugger > Extend Access Token).
4. With that long-lived token, request `me/accounts`. Copy your Page's `id` and `access_token`.
5. In the app: Setup > Facebook Page setup > paste both > Save & test.

A token made without step 3 stops working within hours. After your first post, check from an account that
has no role on your app that the video is visible; posts from an app still in Development mode may not be.

## 6. Autopilot
Turn it on and pick videos per day for each lane. YouTube uses your ideas and trends. Facebook gets money
education only, and needs the AI writer. Posting without asking is a separate box per platform, off by default.
Batch timing posts at 9:00 AM and 2:30 PM Eastern. Android may delay background work; setting the app's battery
use to Unrestricted helps. How many videos a phone or platform will really accept per day is untested.

## 7. YouTube numbers (optional)
Channel performance > Sync YouTube. This asks for read-only access to your channel.

## Not built yet
Facebook view counts, AI-generated footage (scenes are drawn artwork), and a worker for the Supabase cloud queue.

## LiteLLM bridge

`tools/video_idea.py` asks a LiteLLM proxy for a video idea (see the top of the file). In the app, Setup > AI writer accepts the same proxy:

- LiteLLM on this phone (Termux): base URL `http://127.0.0.1:4000/v1`, model `local-free`.
- LiteLLM on another machine: it must be reachable over `https://`, with a key. Plain HTTP to another machine is refused so keys are not sent unprotected.
