package studio.marceline.app;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The production line: script, pictures, voice, render, quality check, library. */
final class Studio {
    interface Progress { void at(String stage) throws Exception; }

    private Studio() {}

    static File produce(Context context, ScriptPackage script, Progress progress) throws Exception {
        List<String> problems = script.editorialProblems();
        if (!problems.isEmpty()) throw new Exception("Editorial check failed: " + String.join(" ", problems));
        if (context.getFilesDir().getUsableSpace() < 200L * 1024 * 1024)
            throw new Exception("The phone is almost full. Free some space, then try again.");
        File work = new File(context.getCacheDir(), "production_" + UUID.randomUUID());
        if (!work.mkdirs()) throw new Exception("Could not create a working folder.");
        try {
            progress.at("pictures");
            List<File> pictures = new ArrayList<>();
            Pictures painter = new Pictures(context);
            boolean paintedOpening = false;
            for (int i = 0; i < script.scenes.size(); i++) {
                File picture = new File(work, "scene" + i + ".png");
                boolean painted = painter.paint(script, i, picture);
                if (i == 0) paintedOpening = painted;
                pictures.add(picture);
            }
            String pictureNote = painter.note();
            progress.at("voice");
            List<File> lines = new ArrayList<>();
            try (Narrator narrator = new Narrator(context)) {
                for (int i = 0; i < script.scenes.size(); i++) {
                    File line = new File(work, "line" + i + ".wav");
                    narrator.record(script.scenes.get(i).narration, line);
                    lines.add(line);
                }
            }
            File voice = new File(work, "voice.wav");
            List<Long> millis = WavAudio.join(lines, voice, 350, 1500);
            long total = 0;
            for (long m : millis) total += m;
            progress.at("render");
            File out = new File(work, "video.mp4");
            // Animate the opening only: it decides whether people keep watching, and it keeps the cost low.
            File clip = null;
            if (paintedOpening) {
                File moving = new File(work, "opening.mp4");
                CogVideo free = new CogVideo(context);
                if (free.isConnected() && millis.get(0) <= 5000 && !Rest.resting(context, "cogvideo")) {
                    progress.at("animation");
                    try {
                        free.animate(pictures.get(0), script.scenes.get(0).visual, moving);
                        clip = moving;
                        pictureNote += ", opening animated by CogVideo";
                    } catch (Exception error) {
                        Rest.rest(context, "cogvideo", error.getMessage());
                        pictureNote += ". CogVideo: " + error.getMessage();
                    }
                }
                // Paid, and only if the owner saved a fal.ai key.
                Fal fal = new Fal(context);
                int seconds = Fal.seconds(millis.get(0));
                if (clip == null && fal.isConnected() && seconds > 0) {
                    progress.at("animation");
                    try {
                        fal.animate(pictures.get(0), script.scenes.get(0).visual, seconds, moving);
                        clip = moving;
                        pictureNote += ", opening animated by fal.ai";
                    } catch (Exception error) {
                        pictureNote += ". fal.ai: " + error.getMessage();
                    }
                }
            }
            List<WordCaptions> captions = new ArrayList<>();
            for (int i = 0; i < script.scenes.size(); i++)
                captions.add(new WordCaptions(script.scenes.get(i).narration, millis.get(i)));
            try {
                VideoComposer.compose(context, pictures, clip, captions, millis, voice, out);
            } catch (Exception error) {
                if (clip == null) throw error;
                // A clip that will not join must not cost the whole video.
                out.delete();
                pictureNote += ". The moving clip could not be joined.";
                List<WordCaptions> again = new ArrayList<>();
                for (int i = 0; i < script.scenes.size(); i++)
                    again.add(new WordCaptions(script.scenes.get(i).narration, millis.get(i)));
                VideoComposer.compose(context, pictures, null, again, millis, voice, out);
            }
            progress.at("quality check");
            VideoInspector.check(out, millis);
            progress.at("library");
            File stored = new VideoCapsuleStore(context).adopt(out, script.title);
            Library.describe(stored, script);
            Library.save(stored, Library.info(stored).put("pictures", pictureNote));
            return stored;
        } finally {
            File[] files = work.listFiles();
            if (files != null) for (File f : files) f.delete();
            work.delete();
        }
    }
}
