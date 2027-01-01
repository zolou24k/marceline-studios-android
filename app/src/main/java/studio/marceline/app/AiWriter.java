package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

/**
 * Writes ideas and scripts. Uses the owner's own OpenAI-compatible provider if one is set,
 * otherwise BMO. Nothing is bundled: without either one, this reports that it is not set up.
 */
final class AiWriter {
    private final SharedPreferences prefs;
    private final SecretStore secrets;
    private final BmoSharedBrainClient bmo;
    private final Cloudflare cloudflare;
    private final Context context;

    AiWriter(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences("marceline_ai", Context.MODE_PRIVATE);
        secrets = new SecretStore(context);
        bmo = new BmoSharedBrainClient(context);
        cloudflare = new Cloudflare(context);
        this.context = context.getApplicationContext();
    }

    String baseUrl() { return prefs.getString("base_url", ""); }
    String model() { return prefs.getString("model", ""); }

    void save(String baseUrl, String model, String key) throws Exception {
        prefs.edit().putString("base_url", baseUrl.trim().replaceAll("/+$", "")).putString("model", model.trim()).apply();
        if (!key.trim().isEmpty()) secrets.put("ai_key", key.trim());
    }

    private boolean hasOwnProvider() {
        // A server on this phone (LiteLLM in Termux) may run without a key.
        return Http.isAllowed(baseUrl()) && !model().isEmpty() && (baseUrl().startsWith("http://") || !secrets.get("ai_key").isEmpty());
    }

    boolean isConfigured() { return hasOwnProvider() || cloudflare.isConnected() || bmo.isConfigured(); }

    String describe() {
        if (hasOwnProvider()) return "AI writer: " + model();
        if (cloudflare.isConnected()) return "AI writer: through Cloudflare";
        if (bmo.isConfigured()) return "AI writer: through BMO";
        return "AI writer: not set up";
    }

    /** Tries each writer in turn, so one running out does not stop the studio. */
    String complete(String system, String user) throws Exception {
        Exception last = null;
        String[] names = {"writer", "cloudflare_text", "bmo"};
        boolean[] ready = {hasOwnProvider(), cloudflare.isConnected(), bmo.isConfigured()};
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < names.length; i++) {
                // Resting writers get one more try only when nobody else could answer.
                if (!ready[i] || (pass == 0) == Rest.resting(context, names[i])) continue;
                try {
                    String answer = i == 0 ? own(system, user) : i == 1 ? cloudflare.complete(system, user) : bmo.complete(system, user);
                    Rest.wake(context, names[i]);
                    return answer;
                } catch (Exception error) {
                    last = error;
                    Rest.rest(context, names[i], error.getMessage());
                }
            }
            if (last != null) break;
        }
        if (last != null) throw last;
        throw new IllegalStateException("Set up Cloudflare, an AI writer or BMO first.");
    }

    private String own(String system, String user) throws Exception {
            JSONObject body = new JSONObject()
                    .put("model", model())
                    .put("temperature", 0.8)
                    .put("messages", new JSONArray()
                            .put(new JSONObject().put("role", "system").put("content", system))
                            .put(new JSONObject().put("role", "user").put("content", user)));
            String response = Http.request("POST", baseUrl() + "/chat/completions", secrets.get("ai_key"), body.toString());
            return new JSONObject(response).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
    }

    ScriptPackage writeScript(String idea) throws Exception {
        return writeScript(idea, Lanes.YOUTUBE);
    }

    ScriptPackage writeScript(String idea, String lane) throws Exception {
        boolean money = Lanes.FACEBOOK.equals(lane);
        String notes = Research.notes(context);
        ScriptPackage script = ScriptPackage.parse(complete(ScriptPackage.SYSTEM_PROMPT
                + (money ? Lanes.MONEY_RULES : " Genre: " + Looks.GENRES[Looks.genre(context)] + ". Tell one story with a problem, a twist and a payoff.")
                + (notes.isEmpty() ? "" : " Techniques seen in popular videos lately (use your own words): " + notes),
                "Write the video for this idea:\n" + idea));
        return money ? Lanes.withDisclaimer(script) : script;
    }

    String newMoneyIdea(List<String> recentTitles) throws Exception {
        return complete("You plan short educational videos. Reply with one video idea as a single plain sentence. No lists, no quotes."
                        + Lanes.MONEY_RULES,
                "Already made, do not repeat: " + recentTitles).trim().replaceAll("[\\r\\n]+", " ");
    }

    String newIdea(List<String> trends, List<String> recentTitles) throws Exception {
        String answer = complete(
                "You plan original short vertical videos. Reply with one video idea as a single plain sentence. No lists, no quotes.",
                "Genre and techniques (inspiration only, do not copy anyone's work): " + trends
                        + "\nAlready made, do not repeat: " + recentTitles
                        + "\nAvoid tragedies, politics, medical claims and named private people.");
        return answer.trim().replaceAll("[\\r\\n]+", " ");
    }
}
