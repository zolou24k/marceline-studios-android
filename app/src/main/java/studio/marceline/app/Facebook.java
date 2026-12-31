package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Posts videos to the owner's own Facebook Page with a Page access token that the owner pastes in. */
final class Facebook {
    static final String VERSION = "v26.0";
    private final SharedPreferences prefs;
    private final SecretStore secrets;

    Facebook(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("marceline_facebook", Context.MODE_PRIVATE);
        secrets = new SecretStore(context);
    }

    String pageId() { return prefs.getString("page_id", ""); }

    String pageName() { return prefs.getString("page_name", ""); }

    boolean isConnected() { return !pageId().isEmpty() && !secrets.get("facebook_page_token").isEmpty(); }

    void save(String pageId, String token) throws Exception {
        String id = pageId.trim();
        if (!id.matches("\\d{5,30}")) throw new Exception("The Page ID is a long number.");
        if (!id.equals(pageId())) prefs.edit().remove("page_name").apply();
        prefs.edit().putString("page_id", id).apply();
        if (!token.trim().isEmpty()) secrets.put("facebook_page_token", token.trim());
    }

    void disconnect() throws Exception {
        prefs.edit().clear().apply();
        secrets.put("facebook_page_token", "");
    }

    /** Reads the Page's name and follower count, which also proves the token is accepted. */
    JSONObject check() throws Exception {
        JSONObject page = new JSONObject(Http.request("GET", "https://graph.facebook.com/" + VERSION + "/" + pageId()
                + "?fields=name,followers_count", secrets.get("facebook_page_token"), null));
        prefs.edit().putString("page_name", page.optString("name")).apply();
        return page;
    }

    static String field(String boundary, String name, String value) {
        return "--" + boundary + "\r\nContent-Disposition: form-data; name=\"" + name + "\"\r\n\r\n" + value + "\r\n";
    }

    /** Publishes publicly. Marked "uploading" first so an interrupted upload is never posted twice. */
    String upload(File video) throws Exception {
        if (!isConnected()) throw new Exception("Connect your Facebook Page in Setup first.");
        JSONObject info = Library.info(video);
        if (Library.UPLOADED.equals(info.optString("fb_upload"))) throw new Exception("Already on Facebook.");
        String boundary = "marceline" + System.nanoTime();
        String description = info.optString("description");
        if (!description.contains(Lanes.DISCLAIMER)) description = (description + "\n\nMade with AI tools.").trim();
        byte[] head = (field(boundary, "access_token", secrets.get("facebook_page_token"))
                + field(boundary, "title", ScriptPackage.shorten(info.optString("title", video.getName()), 100))
                + field(boundary, "description", ScriptPackage.shorten(description, 4900))
                + "--" + boundary + "\r\nContent-Disposition: form-data; name=\"source\"; filename=\"video.mp4\"\r\n"
                + "Content-Type: video/mp4\r\n\r\n").getBytes(StandardCharsets.UTF_8);
        byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8);

        HttpURLConnection c = (HttpURLConnection) new URL(
                "https://graph-video.facebook.com/" + VERSION + "/" + pageId() + "/videos").openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(20000);
        c.setReadTimeout(120000);
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
        c.setFixedLengthStreamingMode(head.length + video.length() + tail.length);
        Library.save(video, info.put("fb_upload", Library.UPLOADING));
        try (OutputStream out = c.getOutputStream(); InputStream in = new FileInputStream(video)) {
            out.write(head);
            byte[] buffer = new byte[256 * 1024];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            out.write(tail);
        }
        int code = c.getResponseCode();
        if (code != 200) {
            if (code >= 400 && code < 500) Library.save(video, info.put("fb_upload", Library.NOT_UPLOADED));
            throw new Exception("Facebook upload failed (HTTP " + code + "): " + Http.read(c.getErrorStream()));
        }
        String id = new JSONObject(Http.read(c.getInputStream())).getString("id");
        Library.save(video, info.put("fb_upload", Library.UPLOADED).put("facebook_id", id));
        return id;
    }
}
