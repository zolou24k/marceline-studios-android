package studio.marceline.app;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Settings and scheduling for unattended production. Uploading stays off until the owner turns it on. */
final class Autopilot {
    private Autopilot() {}

    static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("marceline_autopilot", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context c) { return prefs(c).getBoolean("enabled", false); }
    static int perDay(Context c) { return prefs(c).getInt("per_day", 2); }
    static boolean autoUpload(Context c) { return prefs(c).getBoolean("auto_upload", false); }

    static void save(Context c, boolean enabled, int perDay, boolean autoUpload) {
        prefs(c).edit().putBoolean("enabled", enabled).putInt("per_day", Math.max(1, Math.min(10, perDay)))
                .putBoolean("auto_upload", autoUpload).apply();
        schedule(c);
    }

    static void schedule(Context c) {
        WorkManager work = WorkManager.getInstance(c.getApplicationContext());
        if (!enabled(c)) { work.cancelUniqueWork("autopilot"); return; }
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(ProductionWorker.class, 2, TimeUnit.HOURS)
                .setConstraints(new Constraints.Builder().setRequiresBatteryNotLow(true).build()).build();
        work.enqueueUniquePeriodicWork("autopilot", ExistingPeriodicWorkPolicy.UPDATE, request);
    }

    /** Works through the queue now, for videos the owner asked for. */
    static void runNow(Context c) {
        WorkManager.getInstance(c.getApplicationContext()).enqueueUniqueWork("produce-now",
                ExistingWorkPolicy.APPEND_OR_REPLACE, new OneTimeWorkRequest.Builder(ProductionWorker.class).build());
    }

    private static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date()); }

    static int madeToday(Context c) {
        return today().equals(prefs(c).getString("day", "")) ? prefs(c).getInt("made", 0) : 0;
    }

    static void countOne(Context c) {
        int made = madeToday(c) + 1;
        prefs(c).edit().putString("day", today()).putInt("made", made).apply();
    }

    static void note(Context c, String message) {
        prefs(c).edit().putString("last", new SimpleDateFormat("MMM d h:mm a", Locale.US).format(new Date()) + " • " + message).apply();
    }

    static String lastNote(Context c) { return prefs(c).getString("last", "Nothing has run yet."); }
}
