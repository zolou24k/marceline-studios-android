package studio.marceline.app;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.Transformer;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Turns scene pictures plus the voice track into an H.264/AAC MP4 on the phone. Blocks; not for the UI thread. */
final class VideoComposer {
    private VideoComposer() {}

    static void compose(Context context, List<File> pictures, List<Long> millis, File voice, File out) throws Exception {
        List<EditedMediaItem> video = new ArrayList<>();
        for (int i = 0; i < pictures.size(); i++) {
            MediaItem item = new MediaItem.Builder().setUri(Uri.fromFile(pictures.get(i))).setImageDurationMs(millis.get(i)).build();
            video.add(new EditedMediaItem.Builder(item).setFrameRate(30).setDurationUs(millis.get(i) * 1000).build());
        }
        EditedMediaItem audio = new EditedMediaItem.Builder(MediaItem.fromUri(Uri.fromFile(voice))).build();
        Composition composition = new Composition.Builder(
                new EditedMediaItemSequence(video),
                new EditedMediaItemSequence(Collections.singletonList(audio))).build();

        Handler main = new Handler(Looper.getMainLooper());
        CountDownLatch finished = new CountDownLatch(1);
        Exception[] failure = {null};
        Transformer[] running = {null};
        main.post(() -> {
            try {
                running[0] = new Transformer.Builder(context.getApplicationContext())
                        .setVideoMimeType(MimeTypes.VIDEO_H264)
                        .setAudioMimeType(MimeTypes.AUDIO_AAC)
                        .addListener(new Transformer.Listener() {
                            @Override public void onCompleted(Composition c, ExportResult result) { finished.countDown(); }
                            @Override public void onError(Composition c, ExportResult result, ExportException error) {
                                failure[0] = error;
                                finished.countDown();
                            }
                        }).build();
                running[0].start(composition, out.getAbsolutePath());
            } catch (Exception error) {
                failure[0] = error;
                finished.countDown();
            }
        });
        if (!finished.await(6, TimeUnit.MINUTES)) {
            main.post(() -> { if (running[0] != null) running[0].cancel(); });
            throw new Exception("Rendering took too long.");
        }
        if (failure[0] != null) throw new Exception("Rendering failed: " + failure[0].getMessage(), failure[0]);
    }
}
