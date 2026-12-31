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
            List<android.graphics.Bitmap> captions = new ArrayList<>();
            for (int i = 0; i < script.scenes.size(); i++) {
                File picture = new File(work, "scene" + i + ".png");
                FrameRenderer.background(script, i, picture);
                pictures.add(picture);
                captions.add(FrameRenderer.captions(script, i));
            }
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
            VideoComposer.compose(context, pictures, captions, millis, voice, out);
            progress.at("quality check");
            VideoInspector.check(out, total);
            progress.at("library");
            File stored = new VideoCapsuleStore(context).adopt(out, script.title);
            Library.describe(stored, script);
            return stored;
        } finally {
            File[] files = work.listFiles();
            if (files != null) for (File f : files) f.delete();
            work.delete();
        }
    }
}
