package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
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
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Paid AI animation of the opening picture through fal.ai (MiniMax H3 Max, 480p).
 * The app counts what it asks for and never starts a clip that would pass the owner's monthly limit.
 */
final class Fal {
    static final String MODEL = "minimax/h3-max/image-to-video";
    /** US cents per second at 480p, as listed by fal.ai in December 2026. */
    static final int CENTS_PER_SECOND = 5;
    static final int DEFAULT_LIMIT_CENTS = 650;
    private static final Object MONEY = new Object();
    private final SharedPreferences prefs;
    private final SecretStore secrets;

    Fal(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("marceline_fal", Context.MODE_PRIVATE);
        secrets = new SecretStore(context);
    }

    boolean isConnected() { return !secrets.get("fal_key").isEmpty(); }

    int limitCents() { return prefs.getInt("limit", DEFAULT_LIMIT_CENTS); }

    private static String month() { return new SimpleDateFormat("yyyy-MM", Locale.US).format(new Date()); }

    int spentCents() { return month().equals(prefs.getString("month", "")) ? prefs.getInt("spent", 0) : 0; }

    void save(String key, int limitCents) throws Exception {
        prefs.edit().putInt("limit", Math.max(0, Math.min(1300, limitCents))).apply();
        String clean = key.trim().replaceFirst("(?i)^key\\s+", "");
        if (!clean.isEmpty()) secrets.put("fal_key", clean);
    }

    void disconnect() throws Exception { secrets.put("fal_key", ""); }

    /** Whole seconds to ask for, or 0 when the line is too long to be worth animating. */
    static int seconds(long sceneMillis) {
        int s = (int) Math.max(5, (sceneMillis + 999) / 1000);
        return s <= 8 ? s : 0;
    }

    static boolean fits(int spent, int cost, int limit) { return spent + cost <= limit; }

    private boolean reserve(int cents) {
        synchronized (MONEY) {
            int spent = spentCents();
            if (!fits(spent, cents, limitCents())) return false;
            return prefs.edit().putString("month", month()).putInt("spent", spent + cents).commit();
        }
    }

    private void refund(int cents) {
        synchronized (MONEY) { prefs.edit().putInt("spent", Math.max(0, spentCents() - cents)).commit(); }
    }

    private JSONObject call(String method, String address, String json) throws Exception {
        if (!address.startsWith("https://queue.fal.run/")) throw new Exception("Unexpected address from fal.ai.");
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(20000);
            c.setReadTimeout(60000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Authorization", "Key " + secrets.get("fal_key"));
            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = c.getOutputStream()) { out.write(json.getBytes(StandardCharsets.UTF_8)); }
            }
            int code = c.getResponseCode();
            if (code >= 300) throw new Refused(code, "fal.ai returned HTTP " + code + ": "
                    + ScriptPackage.shorten(Http.read(c.getErrorStream()), 200));
            return new JSONObject(Http.read(c.getInputStream()));
        } finally {
            c.disconnect();
        }
    }

    private static final class Refused extends Exception {
        final int code;
        Refused(int code, String message) { super(message); this.code = code; }
    }

    /** Turns the picture into a moving clip. Costs money once fal.ai accepts the request. */
    void animate(File picture, String visual, int seconds, File out) throws Exception {
        int cost = seconds * CENTS_PER_SECOND;
        Bitmap bitmap = BitmapFactory.decodeFile(picture.getPath());
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, jpeg);
        bitmap.recycle();
        JSONObject body = new JSONObject()
                .put("prompt", ScriptPackage.shorten(visual, 900) + ". Lively character animation, smooth cinematic camera move.")
                .put("image_url", "data:image/jpeg;base64," + Base64.encodeToString(jpeg.toByteArray(), Base64.NO_WRAP))
                .put("duration", seconds).put("resolution", "480P");
        if (!reserve(cost)) throw new Exception("This month's animation limit is used up.");
        JSONObject job;
        try {
            job = call("POST", "https://queue.fal.run/" + MODEL, body.toString());
        } catch (Refused refused) {
            // A clear rejection is not billed. Any other failure might be, so it stays counted.
            if (refused.code >= 400 && refused.code < 500) refund(cost);
            throw refused;
        }
        String status = job.getString("status_url"), result = job.getString("response_url");
        long stopAt = System.currentTimeMillis() + 3 * 60 * 1000L;
        while (!"COMPLETED".equals(call("GET", status, null).optString("status"))) {
            if (System.currentTimeMillis() > stopAt) throw new Exception("fal.ai took too long.");
            Thread.sleep(3000);
        }
        String address = call("GET", result, null).getJSONObject("video").getString("url");
        if (!address.startsWith("https://")) throw new Exception("fal.ai sent no video.");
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
