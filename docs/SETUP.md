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
4. In the app: Connect YouTube > choose visibility > Connect account.

No client secret or API key goes into the app.

## 3. AI writer (one of these)
- **Own key:** AI writer setup. Base URL, model name and key of any OpenAI-compatible service.
- **BMO:** start BMO's backend with `BMO_AGENCY_API_TOKEN` set and a text provider configured, then Connect to BMO.

## 4. Voice
The app uses the phone's text-to-speech (Android settings > Text-to-speech output).

## 5. Autopilot
Turn it on and pick videos per day. "Upload without asking" is separate and off by default.
Android may delay background work; setting the app's battery use to Unrestricted helps.

## Not built yet
Facebook posting, live view/subscriber sync, AI-generated footage (scenes are drawn artwork),
a worker for the Supabase cloud queue, and the Marceline visual redesign.
