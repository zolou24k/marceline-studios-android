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
            boolean made = false;
            try {
                made = produceOne(context);
                if (Autopilot.enabled(context) && !Autopilot.batches(context)) {
                    for (String lane : new String[]{Lanes.YOUTUBE, Lanes.FACEBOOK}) {
                        if (!Autopilot.autoPost(context, lane)) continue;
                        // One platform failing must not stop the other.
                        try { Publisher.next(context, lane); }
                        catch (Exception error) { Autopilot.note(context, "Posting to " + lane + " failed: " + error.getMessage()); }
                    }
                }
            } catch (Exception error) {
                Autopilot.note(context, "Problem: " + error.getMessage());
            }
            try { if (YouTube.statsConnected(context)) YouTube.syncStats(context, YouTube.silentStatsToken(context)); }
            catch (Exception notNow) { /* the last synced numbers stay on screen */ }
            // One video per run keeps within Android's time limit; book another while there is more to do.
            if (made && hasMore(context)) Autopilot.runNow(context);
            return Result.success();
        }
    }

    private boolean hasMore(Context context) {
        try {
            for (PersistentProductionJournal.Job job : new PersistentProductionJournal(context).list())
                if ("video".equals(job.type) && job.state == PersistentProductionJournal.JobState.QUEUED) return true;
        } catch (Exception unreadable) {
            return false;
        }
        return Autopilot.enabled(context) && wantedLane(context) != null && new AiWriter(context).isConfigured();
    }

    /** The lane that still owes videos today; null when the daily numbers are met. */
    private String wantedLane(Context context) {
        int youtube = Autopilot.madeToday(context, Lanes.YOUTUBE), facebook = Autopilot.madeToday(context, Lanes.FACEBOOK);
        boolean wantYouTube = youtube < Autopilot.perDay(context);
        boolean wantFacebook = facebook < Autopilot.perDay(context)
                && new Facebook(context).isConnected() && new AiWriter(context).isConfigured();
        if (wantFacebook && (!wantYouTube || facebook < youtube)) return Lanes.FACEBOOK;
        return wantYouTube ? Lanes.YOUTUBE : null;
    }

    private boolean produceOne(Context context) throws Exception {
        PersistentProductionJournal journal = new PersistentProductionJournal(context);
        AiWriter writer = new AiWriter(context);
        PersistentProductionJournal.Job job = journal.claimNext("video");
        String wanted = Autopilot.enabled(context) ? wantedLane(context) : null;
        // Once a day, look at what is doing well before writing.
        if ((job != null || wanted != null) && writer.isConfigured() && Research.stale(context)) Research.refresh(context);
        if (job == null && wanted != null) {
            addAutomaticJob(context, journal, writer, wanted);
            job = journal.claimNext("video");
        }
        if (job == null) return false;
        try {
            String lane = Lanes.of(job.idempotencyKey);
            ScriptPackage script;
            journal.checkpoint(job.id, "script");
            if (writer.isConfigured()) script = writer.writeScript(job.prompt, lane);
            else if (Lanes.FACEBOOK.equals(lane)) script = ScriptPackage.fromText(job.prompt);
            else script = Storyboard.plan(job.prompt, Looks.GENRES[Looks.genre(context)]);
            if (Lanes.FACEBOOK.equals(lane) && script.offlineDraft) script = Lanes.withDisclaimer(script);
            final String id = job.id;
            File video = Studio.produce(context, script, stage -> journal.checkpoint(id, stage));
            Library.save(video, Library.info(video).put("lane", lane));
            journal.finish(job.id, true, "");
            Autopilot.countOne(context, lane);
            Autopilot.note(context, "Made: " + Library.info(video).optString("title"));
            return true;
        } catch (Exception error) {
            journal.finish(job.id, false, error.getMessage());
            throw error;
        }
    }

    /** Takes the next unused idea from the idea desk; if there is none, asks the AI writer for one. */
    private void addAutomaticJob(Context context, PersistentProductionJournal journal, AiWriter writer, String lane) throws Exception {
        if (Lanes.FACEBOOK.equals(lane)) {
            String money = writer.newMoneyIdea(Library.titles(context));
            journal.enqueue(Lanes.FACEBOOK_KEY + "idea:" + money, "video", money);
            return;
        }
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
        String idea = writer.newIdea(java.util.Arrays.asList(Research.notes(context), Looks.GENRES[Looks.genre(context)] + " story"), Library.titles(context));
        journal.enqueue("idea:" + idea, "video", idea);
    }
}
