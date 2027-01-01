package studio.marceline.app;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * AI Horde: free pictures made by volunteers' computers, no account needed. Slow at busy times.
 * Prompts are processed on those volunteers' machines.
 */
final class Horde {
    private static final String API = "https://aihorde.net/api/v2/generate/";

    private static JSONObject call(String method, String address, String json) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("apikey", "0000000000");
            c.setRequestProperty("Client-Agent", "MarcelineStudios:0.3:github.com/zolou24k/marceline-studios-android");
            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                try (OutputStream out = c.getOutputStream()) { out.write(json.getBytes(StandardCharsets.UTF_8)); }
            }
            int code = c.getResponseCode();
            if (code >= 300) throw new Exception("AI Horde HTTP " + code + ": " + ScriptPackage.shorten(Http.read(c.getErrorStream()), 200));
            return new JSONObject(Http.read(c.getInputStream()));
        } finally {
            c.disconnect();
        }
    }

    static void picture(String prompt, File out, long waitMillis) throws Exception {
        JSONObject body = new JSONObject().put("prompt", ScriptPackage.shorten(prompt, 900))
                .put("params", new JSONObject().put("width", 384).put("height", 640).put("steps", 16).put("n", 1))
                .put("nsfw", false).put("censor_nsfw", true).put("r2", true);
        String id = call("POST", API + "async", body.toString()).getString("id");
        long stopAt = System.currentTimeMillis() + waitMillis;
        while (true) {
            Thread.sleep(4000);
            JSONObject check = call("GET", API + "check/" + id, null);
            if (check.optBoolean("done")) break;
            if (check.optBoolean("faulted") || !check.optBoolean("is_possible", true)) throw new Exception("AI Horde cannot make this picture now.");
            if (System.currentTimeMillis() > stopAt) {
                call("DELETE", API + "status/" + id, null);
                throw new Exception("AI Horde is too busy right now.");
            }
        }
        JSONObject made = call("GET", API + "status/" + id, null).getJSONArray("generations").getJSONObject(0);
        if (made.optBoolean("censored")) throw new Exception("AI Horde withheld the picture.");
        String address = made.getString("img");
        if (!address.startsWith("https://")) throw new Exception("AI Horde sent no picture address.");
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        Bitmap small;
        try (InputStream in = c.getInputStream()) {
            small = BitmapFactory.decodeStream(in);
        } finally {
            c.disconnect();
        }
        if (small == null) throw new Exception("AI Horde picture could not be read.");
        Bitmap tall = Bitmap.createBitmap(FrameRenderer.WIDTH, FrameRenderer.HEIGHT, Bitmap.Config.ARGB_8888);
        int width = Math.min(small.getWidth(), small.getHeight() * FrameRenderer.WIDTH / FrameRenderer.HEIGHT);
        int left = (small.getWidth() - width) / 2;
        new Canvas(tall).drawBitmap(small, new Rect(left, 0, left + width, small.getHeight()),
                new Rect(0, 0, FrameRenderer.WIDTH, FrameRenderer.HEIGHT), new Paint(Paint.FILTER_BITMAP_FLAG));
        small.recycle();
        try (FileOutputStream stream = new FileOutputStream(out)) {
            if (!tall.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new Exception("Could not save a scene picture.");
        } finally {
            tall.recycle();
        }
    }
}
