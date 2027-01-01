package studio.marceline.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Zhipu's free CogVideoX-Flash model (China platform): moves the opening picture. */
final class CogVideo {
    private static final String API = "https://open.bigmodel.cn/api/paas/v4/";
    private final SecretStore secrets;

    CogVideo(Context context) { secrets = new SecretStore(context); }

    boolean isConnected() { return !secrets.get("zhipu_key").isEmpty(); }

    void save(String key) throws Exception { secrets.put("zhipu_key", Cloudflare.cleanToken(key)); }

    void animate(File picture, String visual, File out) throws Exception {
        Bitmap bitmap = BitmapFactory.decodeFile(picture.getPath());
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, jpeg);
        bitmap.recycle();
        JSONObject body = new JSONObject().put("model", "cogvideox-flash")
                .put("prompt", ScriptPackage.shorten(visual, 400) + ". Lively character motion, smooth camera move.")
                .put("image_url", Base64.encodeToString(jpeg.toByteArray(), Base64.NO_WRAP));
        String key = secrets.get("zhipu_key");
        String id = new JSONObject(Http.request("POST", API + "videos/generations", key, body.toString())).getString("id");
        long stopAt = System.currentTimeMillis() + 3 * 60 * 1000L;
        JSONObject result;
        while (true) {
            Thread.sleep(5000);
            result = new JSONObject(Http.request("GET", API + "async-result/" + id, key, null));
            String status = result.optString("task_status");
            if ("SUCCESS".equals(status)) break;
            if ("FAIL".equals(status)) throw new Exception("CogVideo could not animate this picture.");
            if (System.currentTimeMillis() > stopAt) throw new Exception("CogVideo took too long.");
        }
        String address = result.getJSONArray("video_result").getJSONObject(0).getString("url");
        if (!address.startsWith("https://")) throw new Exception("CogVideo sent no video.");
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        try (InputStream in = c.getInputStream(); OutputStream stream = new FileOutputStream(out)) {
            byte[] buffer = new byte[64 * 1024];
            int n;
            long total = 0;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > 60L * 1024 * 1024) throw new Exception("The clip is unexpectedly large.");
                stream.write(buffer, 0, n);
            }
        } finally {
            c.disconnect();
        }
    }
}
