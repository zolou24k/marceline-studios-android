package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Client for BMO's backend (the agency-backend service in the BMO repository).
 * Uses its real contract: GET /health and POST /api/v1/model-router/invoke with a bearer token.
 */
public final class BmoSharedBrainClient {
    private final SharedPreferences prefs;
    private final SecretStore secrets;

    public BmoSharedBrainClient(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("marceline_bmo_link", Context.MODE_PRIVATE);
        secrets = new SecretStore(context);
    }

    public String getBaseUrl() { return prefs.getString("service_base_url", ""); }

    public void save(String baseUrl, String token) throws Exception {
        prefs.edit().putString("service_base_url", baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "")).apply();
        if (token != null && !token.trim().isEmpty()) secrets.put("bmo_token", token.trim());
    }

    public boolean isConfigured() {
        return Http.isAllowed(getBaseUrl()) && !secrets.get("bmo_token").isEmpty();
    }

    public String healthCheck() throws Exception {
        return Http.request("GET", getBaseUrl() + "/health", null, null);
    }

    /** BMO's public trend, video and community feed titles. */
    public String research() throws Exception {
        return Http.request("GET", getBaseUrl() + "/api/v1/creator/research/discover?limit=30", secrets.get("bmo_token"), null);
    }

    public String complete(String system, String user) throws Exception {
        JSONObject body = new JSONObject()
                .put("task", "text")
                .put("temperature", 0.8)
                .put("max_output_tokens", 1500)
                .put("messages", new JSONArray()
                        .put(new JSONObject().put("role", "system").put("content", system))
                        .put(new JSONObject().put("role", "user").put("content", user)));
        String response = Http.request("POST", getBaseUrl() + "/api/v1/model-router/invoke", secrets.get("bmo_token"), body.toString());
        return new JSONObject(response).getString("content");
    }
}
