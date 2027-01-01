package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;

/** A source that ran out or failed rests for a while, and the next one takes its turn. */
final class Rest {
    private Rest() {}

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("marceline_rest", Context.MODE_PRIVATE);
    }

    /** Used-up allowances get hours; a passing problem gets minutes. */
    static long howLong(String error) {
        String e = error == null ? "" : error.toLowerCase(java.util.Locale.ROOT);
        if (e.contains("429") || e.contains("quota") || e.contains("limit") || e.contains("neurons")) return 6L * 60 * 60 * 1000;
        if (e.contains("401") || e.contains("403")) return 60L * 60 * 1000;
        return 10L * 60 * 1000;
    }

    static boolean resting(Context c, String source) { return System.currentTimeMillis() < prefs(c).getLong(source, 0); }

    static void rest(Context c, String source, String error) {
        prefs(c).edit().putLong(source, System.currentTimeMillis() + howLong(error)).apply();
    }

    static void wake(Context c, String source) { prefs(c).edit().remove(source).apply(); }
}
