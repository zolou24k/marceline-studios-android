package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;

/** The owner's chosen picture style and story genre; autopilot uses the same choice. */
final class Looks {
    static final String[] STYLES = {"2D cartoon", "Blocky toy world", "Anime", "Storybook painting", "3D animation"};
    private static final String[] PROMPTS = {
            "Polished 2D animated film still, bold outlines, rich colors",
            "Blocky voxel toy world, everything built from cubes and bricks, glossy 3D render",
            "Detailed anime film still, dramatic light",
            "Hand painted storybook illustration, soft texture, warm light",
            "3D animated feature film still, expressive character, soft global light"};
    static final String[] GENRES = {"Adventure", "Mystery", "Spooky", "Comedy", "Fantasy", "Science fiction"};

    private Looks() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("marceline_looks", Context.MODE_PRIVATE);
    }

    static int style(Context c) { return Math.max(0, Math.min(STYLES.length - 1, prefs(c).getInt("style", 0))); }
    static int genre(Context c) { return Math.max(0, Math.min(GENRES.length - 1, prefs(c).getInt("genre", 0))); }
    static void save(Context c, int style, int genre) { prefs(c).edit().putInt("style", style).putInt("genre", genre).apply(); }

    static String picturePrompt(int style) {
        return ". " + PROMPTS[style] + ", cinematic composition, detailed background, main subject in the center, "
                + "no text, no letters, no logos, no watermark";
    }
}
