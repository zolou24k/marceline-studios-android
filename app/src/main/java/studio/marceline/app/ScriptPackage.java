package studio.marceline.app;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** A short-video script plus the text-level editorial checks it must pass before rendering. */
final class ScriptPackage {
    static final String SYSTEM_PROMPT =
            "You write original short vertical videos (30 to 60 seconds) with a strong first-line hook. "
            + "Reply with JSON only: {\"hooks\":[string],\"title\":string,\"description\":string,\"tags\":[string],"
            + "\"scenes\":[{\"caption\":string,\"narration\":string,\"visual\":string}]}. "
            + "Each visual describes one picture for an image generator: who, doing what, where, camera angle. "
            + "Repeat the main character's full look in every visual, because each picture is made on its own. "
            + "Use only original characters; if the idea names a character from a show, film or game, invent a new one instead. "
            + "First write 5 different hooks of at most 12 words: a strange fact about the hero, a danger already happening, "
            + "an impossible choice, a secret, a bold question. Make the strongest one the first scene's narration. "
            + "Never start with greetings or 'once upon a time'. Never promise something the video does not show. Keep sentences short. "
            + "Use 4 to 7 scenes. Captions are at most 60 characters. Each narration is 1 or 2 spoken sentences. "
            + "Do not quote or imitate other creators, songs or films. No promises of profit.";

    static final class Scene {
        final String caption, narration, visual;
        Scene(String caption, String narration) { this(caption, narration, ""); }
        Scene(String caption, String narration, String visual) {
            this.caption = caption; this.narration = narration;
            this.visual = visual.isEmpty() ? narration : visual;
        }
    }

    final String title, description;
    final List<String> tags;
    final List<Scene> scenes;
    /** True when built straight from the owner's text, with no AI writer. */
    final boolean offlineDraft;

    ScriptPackage(String title, String description, List<String> tags, List<Scene> scenes, boolean offlineDraft) {
        this.title = title; this.description = description; this.tags = tags; this.scenes = scenes; this.offlineDraft = offlineDraft;
    }

    static ScriptPackage parse(String reply) throws Exception {
        int start = reply.indexOf('{'), end = reply.lastIndexOf('}');
        if (start < 0 || end <= start) throw new Exception("The AI writer did not return a script.");
        JSONObject o = new JSONObject(reply.substring(start, end + 1));
        List<Scene> scenes = new ArrayList<>();
        JSONArray array = o.getJSONArray("scenes");
        for (int i = 0; i < array.length(); i++) {
            JSONObject s = array.getJSONObject(i);
            scenes.add(new Scene(s.optString("caption").trim(), s.getString("narration").trim(), s.optString("visual").trim()));
        }
        List<String> tags = new ArrayList<>();
        JSONArray t = o.optJSONArray("tags");
        if (t != null) for (int i = 0; i < t.length() && i < 10; i++) tags.add(t.getString(i));
        return new ScriptPackage(o.getString("title").trim(), o.optString("description").trim(), tags, scenes, false);
    }

    /** One scene per sentence of the owner's own text. Honest fallback, not creative writing. */
    static ScriptPackage fromText(String idea) {
        String clean = idea.trim().replaceAll("\\s+", " ");
        List<Scene> scenes = new ArrayList<>();
        for (String sentence : clean.split("(?<=[.!?])\\s+")) {
            String[] words = sentence.split(" ");
            for (int from = 0; from < words.length && scenes.size() < 8; from += 30) {
                StringBuilder part = new StringBuilder();
                for (int i = from; i < Math.min(words.length, from + 30); i++) part.append(words[i]).append(' ');
                String text = part.toString().trim();
                scenes.add(new Scene(shorten(text, 60), text));
            }
        }
        return new ScriptPackage(shorten(clean, 90), clean, new ArrayList<>(), scenes, true);
    }

    static String shorten(String text, int max) {
        if (text.length() <= max) return text;
        int cut = text.lastIndexOf(' ', max - 1);
        return text.substring(0, cut > max / 2 ? cut : max - 1) + "…";
    }

    /** Returns the reasons this script may not be produced; empty means it passed. */
    List<String> editorialProblems() {
        List<String> problems = new ArrayList<>();
        if (title.isEmpty()) problems.add("Missing title.");
        if (scenes.isEmpty()) problems.add("No scenes.");
        if (scenes.size() > 8) problems.add("More than 8 scenes.");
        if (!offlineDraft && scenes.size() < 3) problems.add("Fewer than 3 scenes.");
        Set<String> seen = new HashSet<>();
        int words = 0;
        for (Scene s : scenes) {
            int count = s.narration.trim().isEmpty() ? 0 : s.narration.trim().split("\\s+").length;
            words += count;
            if (count == 0) problems.add("A scene has no narration.");
            if (count > 45) problems.add("A scene is too long to read comfortably.");
            if (s.caption.length() > 90) problems.add("A caption is too long.");
            if (!seen.add(s.narration.toLowerCase(Locale.ROOT))) problems.add("A line is repeated.");
        }
        if (!offlineDraft && words < 30) problems.add("Script is too short.");
        if (words > 170) problems.add("Script is longer than a short video.");
        String all = (title + " " + description + " " + joined()).toLowerCase(Locale.ROOT);
        for (String banned : new String[]{"guaranteed return", "guaranteed profit", "get rich quick", "risk-free", "as an ai", "[insert", "lorem ipsum"}) {
            if (all.contains(banned)) problems.add("Contains a blocked phrase: " + banned);
        }
        return problems;
    }

    String joined() {
        StringBuilder out = new StringBuilder();
        for (Scene s : scenes) out.append(s.narration).append(' ');
        return out.toString().trim();
    }
}
