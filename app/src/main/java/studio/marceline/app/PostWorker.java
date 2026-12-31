package studio.marceline.app;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.util.concurrent.TimeUnit;

/** Posts a batch at 9:00 AM and 2:30 PM Eastern, then books the next one. Android may run it a few minutes late. */
public final class PostWorker extends Worker {
    public PostWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    static void schedule(Context context, ExistingWorkPolicy policy) {
        WorkManager work = WorkManager.getInstance(context.getApplicationContext());
        if (!Autopilot.batchesWanted(context)) { work.cancelUniqueWork("post-batch"); return; }
        long delay = Lanes.nextSlot(System.currentTimeMillis()) - System.currentTimeMillis();
        work.enqueueUniqueWork("post-batch", policy, new OneTimeWorkRequest.Builder(PostWorker.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build());
    }

    @NonNull @Override public Result doWork() {
        Context context = getApplicationContext();
        if (!Autopilot.batchesWanted(context)) return Result.success();
        long stopAt = System.currentTimeMillis() + 8 * 60 * 1000L;
        for (String lane : new String[]{Lanes.YOUTUBE, Lanes.FACEBOOK}) {
            if (!Autopilot.autoPost(context, lane)) continue;
            try {
                for (int i = 0; i < Autopilot.batchSize(context); i++) {
                    if (isStopped() || System.currentTimeMillis() > stopAt || !Publisher.next(context, lane)) break;
                }
            } catch (Exception error) {
                Autopilot.note(context, "Posting to " + lane + " failed: " + error.getMessage());
            }
        }
        schedule(context, ExistingWorkPolicy.APPEND_OR_REPLACE);
        return Result.success();
    }
}
