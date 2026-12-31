package studio.marceline.app;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Records narration with the phone's own speech engine (free, no account). Never call on the UI thread. */
final class Narrator implements AutoCloseable {
    private final TextToSpeech tts;
    private volatile CountDownLatch done;
    private volatile boolean failed;

    Narrator(Context context) throws Exception {
        CountDownLatch ready = new CountDownLatch(1);
        int[] status = {TextToSpeech.ERROR};
        tts = new TextToSpeech(context.getApplicationContext(), result -> { status[0] = result; ready.countDown(); });
        if (!ready.await(20, TimeUnit.SECONDS) || status[0] != TextToSpeech.SUCCESS) {
            tts.shutdown();
            throw new Exception("No text-to-speech engine. Install or enable Speech Services by Google in phone settings.");
        }
        tts.setLanguage(Locale.US);
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { done.countDown(); }
            @Override public void onError(String id) { failed = true; done.countDown(); }
        });
    }

    void record(String text, File out) throws Exception {
        done = new CountDownLatch(1);
        failed = false;
        if (tts.synthesizeToFile(text, null, out, out.getName()) != TextToSpeech.SUCCESS
                || !done.await(90, TimeUnit.SECONDS) || failed || out.length() <= 44) {
            throw new Exception("The phone's speech engine could not record the narration.");
        }
    }

    @Override public void close() { tts.shutdown(); }
}
