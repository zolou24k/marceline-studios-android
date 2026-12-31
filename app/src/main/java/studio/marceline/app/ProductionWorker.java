package studio.marceline.app;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.io.File;
import java.util.List;

/**
 * Makes at most one video per run and, if allowed, uploads one.
 * The journal holds the queue, so a killed run is picked up again after its lease expires.
 */
public final class ProductionWorker extends Worker {
    private static final Object ONE_AT_A_TIME = new Object();

    public ProductionWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull @Override public Result doWork() {
        synchronized (ONE_AT_A_TIME) {
            Context context = getApplicationContext();
            try {
                produceOne(context);
                if (Autopilot.enabled(context) && Autopilot.autoUpload(context)) uploadOne(context);
            } catch (Exception error) {
                Autopilot.note(context, "Problem: " + error.getMessage());
            }
            return Result.success();
        }
    }

    private void produceOne(Context context) throws Exception {
        PersistentProductionJournal journal = new PersistentProductionJournal(context);
        AiWriter writer = new AiWriter(context);
        PersistentProductionJournal.Job job = journal.claimNext("video");
        if (job == null && Autopilot.enabled(context) && Autopilot.madeToday(context) < Autopilot.perDay(context)) {
            addAutomaticJob(context, journal, writer);
            job = journal.claimNext("video");
        }
        if (job == null) return;
        try {
            ScriptPackage script;
            journal.checkpoint(job.id, "script");
            if (writer.isConfigured()) script = writer.writeScript(job.prompt);
            else script = ScriptPackage.fromText(job.prompt);
            final String id = job.id;
            File video = Studio.produce(context, script, stage -> journal.checkpoint(id, stage));
            journal.finish(job.id, true, "");
            Autopilot.countOne(context);
            Autopilot.note(context, "Made: " + Library.info(video).optString("title"));
        } catch (Exception error) {
            journal.finish(job.id, false, error.getMessage());
            throw error;
        }
    }

    /** Takes the next unused idea from the idea desk; if there is none, asks the AI writer for one. */
    private void addAutomaticJob(Context context, PersistentProductionJournal journal, AiWriter writer) throws Exception {
        List<String> ideas = IdeaCodec.decode(context.getSharedPreferences("studio", Context.MODE_PRIVATE).getString("ideas", ""));
        for (String idea : ideas) {
            if (!journal.hasKey("idea:" + idea)) {
                journal.enqueue("idea:" + idea, "video", idea);
                return;
            }
        }
        if (!writer.isConfigured()) {
            Autopilot.note(context, "No unused ideas. Add ideas, or set up the AI writer so I can invent them.");
            return;
        }
        String idea = writer.newIdea(TrendFeed.fetch(), Library.titles(context));
        journal.enqueue("idea:" + idea, "video", idea);
    }

    private void uploadOne(Context context) throws Exception {
        for (File video : new VideoCapsuleStore(context).listVideos()) {
            org.json.JSONObject info = Library.info(video);
            // Only videos the studio wrote with AI are posted unattended.
            if (!info.has("title") || info.optBoolean("offline_draft") || !Library.NOT_UPLOADED.equals(info.optString("upload"))) continue;
            YouTube.upload(video, YouTube.silentToken(context), YouTube.privacy(context));
            Autopilot.note(context, "Uploaded: " + info.optString("title"));
            return;
        }
    }
}
