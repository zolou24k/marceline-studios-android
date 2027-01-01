package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.FileOutputStream;

/** The owner's Cloudflare Workers AI account: paints the scene pictures and can write the script. */
final class Cloudflare {
    static final String IMAGE_MODEL = "@cf/black-forest-labs/flux-1-schnell";
    static final String TEXT_MODEL = "@cf/meta/llama-3.3-70b-instruct-fp8-fast";
    private final SharedPreferences prefs;
    private final SecretStore secrets;
    private final Context context;

    Cloudflare(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("marceline_cloudflare", Context.MODE_PRIVATE);
        secrets = new SecretStore(context);
        this.context = context.getApplicationContext();
    }

    String accountId() { return prefs.getString("account", ""); }

    /** True once a test picture has been made with the saved details. */
    boolean verified() { return isConnected() && prefs.getBoolean("verified", false); }

    void markVerified() { prefs.edit().putBoolean("verified", true).apply(); }

    /** Removes what often comes along when a token is pasted. */
    static String cleanToken(String pasted) {
        return pasted.trim().replaceFirst("(?i)^authorization:\\s*", "").replaceFirst("(?i)^bearer\\s+", "").replaceAll("[\\s\"']", "");
    }

    static String explain(String error) {
        if (error != null && (error.contains("HTTP 401") || error.contains("HTTP 403")))
            return "Cloudflare did not accept the token for this account. Check three things:\n\n"
                    + "1. Use a token made with Workers AI > Use REST API > Create a Workers AI API Token. "
                    + "The Global API Key will not work.\n"
                    + "2. Copy the whole token. It is shown only once, so make a new one if unsure.\n"
                    + "3. The Account ID must come from the same page.";
        return String.valueOf(error);
    }

    boolean isConnected() { return !accountId().isEmpty() && !secrets.get("cloudflare_token").isEmpty(); }

    void save(String account, String token) throws Exception {
        String id = account.trim().toLowerCase(java.util.Locale.ROOT);
        if (!id.matches("[0-9a-f]{32}")) throw new Exception("The Account ID is 32 letters and numbers.");
        prefs.edit().putString("account", id).apply();
        String clean = cleanToken(token);
        if (clean.matches("[0-9a-f]{37}")) throw new Exception("That is the Global API Key. Create a Workers AI API Token instead.");
        prefs.edit().putBoolean("verified", false).apply();
        if (!clean.isEmpty()) secrets.put("cloudflare_token", clean);
    }

    void disconnect() throws Exception {
        prefs.edit().clear().apply();
        secrets.put("cloudflare_token", "");
    }

    private String api() { return "https://api.cloudflare.com/client/v4/accounts/" + accountId() + "/ai/"; }

    String complete(String system, String user) throws Exception {
        JSONObject body = new JSONObject().put("model", TEXT_MODEL).put("temperature", 0.8).put("max_tokens", 1800)
                .put("messages", new JSONArray()
                        .put(new JSONObject().put("role", "system").put("content", system))
                        .put(new JSONObject().put("role", "user").put("content", user)));
        String response = Http.request("POST", api() + "v1/chat/completions", secrets.get("cloudflare_token"), body.toString());
        return new JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }

    /** Paints one scene and crops the square result to the tall video shape. */
    void picture(String visual, File out) throws Exception {
        JSONObject body = new JSONObject().put("prompt", ScriptPackage.shorten(visual, 1700) + Looks.picturePrompt(Looks.style(context))).put("steps", 4);
        String response = Http.request("POST", api() + "run/" + IMAGE_MODEL, secrets.get("cloudflare_token"), body.toString());
        byte[] jpeg = Base64.decode(new JSONObject(response).getJSONObject("result").getString("image"), Base64.DEFAULT);
        Bitmap square = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
        if (square == null) throw new Exception("Cloudflare sent a picture that could not be read.");
        Bitmap tall = Bitmap.createBitmap(FrameRenderer.WIDTH, FrameRenderer.HEIGHT, Bitmap.Config.ARGB_8888);
        int width = Math.min(square.getWidth(), square.getHeight() * FrameRenderer.WIDTH / FrameRenderer.HEIGHT);
        int left = (square.getWidth() - width) / 2;
        new Canvas(tall).drawBitmap(square, new Rect(left, 0, left + width, square.getHeight()),
                new Rect(0, 0, FrameRenderer.WIDTH, FrameRenderer.HEIGHT), new Paint(Paint.FILTER_BITMAP_FLAG));
        square.recycle();
        try (FileOutputStream stream = new FileOutputStream(out)) {
            if (!tall.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new Exception("Could not save a scene picture.");
        } finally {
            tall.recycle();
        }
    }
}
