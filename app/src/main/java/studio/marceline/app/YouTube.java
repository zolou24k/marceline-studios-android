package studio.marceline.app;

import android.content.Context;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Tasks;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

/**
 * Uploads to the owner's channel with Google's on-device sign-in. The APK holds no secret:
 * Google recognises the app by its package name and signing fingerprint.
 */
final class YouTube {
    static final String SCOPE = "https://www.googleapis.com/auth/youtube.upload";

    private YouTube() {}

    static AuthorizationRequest request() {
        return AuthorizationRequest.builder().setRequestedScopes(Collections.singletonList(new Scope(SCOPE))).build();
    }

    static AuthorizationRequest statsRequest() {
        return AuthorizationRequest.builder().setRequestedScopes(Collections.singletonList(
                new Scope("https://www.googleapis.com/auth/youtube.readonly"))).build();
    }

    static boolean connected(Context c) {
        return c.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).getBoolean("connected", false);
    }

    static void markConnected(Context c) {
        c.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).edit().putBoolean("connected", true).apply();
    }

    static boolean statsConnected(Context c) {
        return c.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).getBoolean("stats", false);
    }

    static String silentStatsToken(Context context) throws Exception {
        AuthorizationResult result = Tasks.await(
                Identity.getAuthorizationClient(context.getApplicationContext()).authorize(statsRequest()), 30, TimeUnit.SECONDS);
        if (result.hasResolution() || result.getAccessToken() == null) throw new Exception("Connect YouTube numbers again.");
        return result.getAccessToken();
    }

    private static int clamp(long n) { return (int) Math.max(0, Math.min(Integer.MAX_VALUE, n)); }

    /** Copies the channel's own view and subscriber totals into the app. */
    static void syncStats(Context context, String token) throws Exception {
        JSONArray items = new JSONObject(Http.request("GET",
                "https://www.googleapis.com/youtube/v3/channels?part=statistics&mine=true", token, null)).optJSONArray("items");
        if (items == null || items.length() == 0) throw new Exception("That Google account has no YouTube channel.");
        JSONObject s = items.getJSONObject(0).getJSONObject("statistics");
        context.getSharedPreferences("studio", Context.MODE_PRIVATE).edit()
                .putInt("youtube_views", clamp(s.optLong("viewCount")))
                .putInt("youtube_subscribers", clamp(s.optLong("subscriberCount")))
                .putLong("youtube_synced", System.currentTimeMillis()).apply();
        context.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).edit().putBoolean("stats", true).apply();
    }

    /** Access token without showing any screen; fails if the owner has not connected yet. */
    static String silentToken(Context context) throws Exception {
        AuthorizationResult result = Tasks.await(
                Identity.getAuthorizationClient(context.getApplicationContext()).authorize(request()), 30, TimeUnit.SECONDS);
        if (result.hasResolution() || result.getAccessToken() == null) throw new Exception("Open the app and connect YouTube again.");
        return result.getAccessToken();
    }

    static String privacy(Context c) {
        return c.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).getString("privacy", "private");
    }

    static void savePrivacy(Context c, String value) {
        c.getSharedPreferences("marceline_youtube", Context.MODE_PRIVATE).edit().putString("privacy", value).apply();
    }

    static JSONObject metadata(String title, String description, JSONArray tags, String privacy) throws Exception {
        String safeTitle = ScriptPackage.shorten(title.replaceAll("[<>]", "").trim(), 100);
        if (safeTitle.isEmpty()) safeTitle = "Marceline Studios video";
        return new JSONObject()
                .put("snippet", new JSONObject().put("title", safeTitle)
                        .put("description", ScriptPackage.shorten(description.replaceAll("[<>]", ""), 4900))
                        .put("tags", tags == null ? new JSONArray() : tags))
                .put("status", new JSONObject().put("privacyStatus", privacy)
                        .put("selfDeclaredMadeForKids", false).put("containsSyntheticMedia", true));
    }

    /**
     * Resumable upload. The video is marked "uploading" before any bytes are sent; if the app dies midway
     * it stays marked, so it is never posted twice without the owner checking YouTube first.
     */
    static String upload(File video, String token, String privacy) throws Exception {
        JSONObject info = Library.info(video);
        if (Library.UPLOADED.equals(info.optString("upload"))) throw new Exception("Already uploaded.");
        JSONObject body = metadata(info.optString("title", video.getName()), info.optString("description"), info.optJSONArray("tags"), privacy);
        HttpURLConnection start = (HttpURLConnection) new URL(
                "https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status").openConnection();
        start.setRequestMethod("POST");
        start.setDoOutput(true);
        start.setConnectTimeout(20000);
        start.setReadTimeout(60000);
        start.setRequestProperty("Authorization", "Bearer " + token);
        start.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        start.setRequestProperty("X-Upload-Content-Type", "video/mp4");
        start.setRequestProperty("X-Upload-Content-Length", Long.toString(video.length()));
        try (OutputStream out = start.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
        int code = start.getResponseCode();
        String location = start.getHeaderField("Location");
        if (code != 200 || location == null) throw new Exception("YouTube refused the upload (HTTP " + code + "): " + Http.read(start.getErrorStream()));

        Library.save(video, info.put("upload", Library.UPLOADING));
        HttpURLConnection send = (HttpURLConnection) new URL(location).openConnection();
        send.setRequestMethod("PUT");
        send.setDoOutput(true);
        send.setConnectTimeout(20000);
        send.setReadTimeout(120000);
        send.setFixedLengthStreamingMode(video.length());
        send.setRequestProperty("Content-Type", "video/mp4");
        try (InputStream in = new FileInputStream(video); OutputStream out = send.getOutputStream()) {
            byte[] buffer = new byte[256 * 1024];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
        }
        code = send.getResponseCode();
        if (code != 200 && code != 201) {
            // A clear rejection means nothing was published, so it may be tried again.
            if (code >= 400 && code < 500) Library.save(video, info.put("upload", Library.NOT_UPLOADED));
            throw new Exception("YouTube upload failed (HTTP " + code + "): " + Http.read(send.getErrorStream()));
        }
        String id = new JSONObject(Http.read(send.getInputStream())).getString("id");
        Library.save(video, info.put("upload", Library.UPLOADED).put("youtube_id", id));
        return id;
    }
}
