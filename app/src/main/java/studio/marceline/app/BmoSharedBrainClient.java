package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Marceline-side client for an optional BMO shared-brain service.
 * This does not launch or scrape BMO's Android app. It talks only to an explicitly
 * configured HTTPS service endpoint. No endpoint is preconfigured and no secret is bundled.
 */
public final class BmoSharedBrainClient {
    private static final String PREFS = "marceline_bmo_link";
    private static final String BASE_URL = "service_base_url";
    private final Context context;

    public BmoSharedBrainClient(Context context) {
        this.context = context.getApplicationContext();
    }

    public String getBaseUrl() {
        return prefs().getString(BASE_URL, "");
    }

    public void saveBaseUrl(String value) {
        prefs().edit().putString(BASE_URL, value == null ? "" : value.trim()).apply();
    }

    public boolean isConfigured() {
        String value = getBaseUrl();
        return value.startsWith("https://") && value.length() > 10;
    }

    public String healthCheck() throws Exception {
        if (!isConfigured()) throw new IllegalStateException("Set an HTTPS BMO service URL first.");
        HttpURLConnection connection = open(getBaseUrl() + "/health", "GET");
        try {
            int status = connection.getResponseCode();
            String body = read(status >= 200 && status < 400 ? connection.getInputStream() : connection.getErrorStream());
            if (status < 200 || status >= 300) throw new Exception("Service returned HTTP " + status + (body.isEmpty() ? "" : ": " + body));
            return body.isEmpty() ? "HTTP " + status + " — service reachable" : body;
        } finally {
            connection.disconnect();
        }
    }

    /** Calls the future shared-brain API. Requires BMO backend to implement this contract. */
    public String askCreatorBrain(String task, String input) throws Exception {
        if (!isConfigured()) throw new IllegalStateException("BMO service is not configured.");
        JSONObject request = new JSONObject();
        request.put("client", "marceline-studios-android");
        request.put("task", task == null ? "creator_assist" : task);
        request.put("input", input == null ? "" : input);
        HttpURLConnection connection = open(getBaseUrl() + "/v1/creator/assist", "POST");
        try {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            byte[] payload = request.toString().getBytes("UTF-8");
            try (OutputStream out = connection.getOutputStream()) { out.write(payload); }
            int status = connection.getResponseCode();
            String body = read(status >= 200 && status < 400 ? connection.getInputStream() : connection.getErrorStream());
            if (status < 200 || status >= 300) throw new Exception("Creator brain returned HTTP " + status + (body.isEmpty() ? "" : ": " + body));
            JSONObject response = new JSONObject(body);
            if (response.has("output")) return response.optString("output", "");
            return body;
        } finally {
            connection.disconnect();
        }
    }

    private HttpURLConnection open(String address, String method) throws Exception {
        URL url = new URL(address);
        if (!"https".equalsIgnoreCase(url.getProtocol())) throw new IllegalArgumentException("Only HTTPS service endpoints are allowed.");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(8000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept", "application/json");
        return c;
    }

    private String read(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
            StringBuilder text = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
            return text.toString();
        }
    }

    private SharedPreferences prefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
