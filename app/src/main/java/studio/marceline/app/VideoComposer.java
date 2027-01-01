package studio.marceline.app;

import android.content.Context;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.media3.common.Effect;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.effect.BitmapOverlay;
import androidx.media3.effect.MatrixTransformation;
import androidx.media3.effect.OverlayEffect;
import androidx.media3.effect.Presentation;
import androidx.media3.effect.RgbMatrix;
import androidx.media3.transformer.Composition;
import androidx.media3.transformer.EditedMediaItem;
import androidx.media3.transformer.EditedMediaItemSequence;
import androidx.media3.transformer.Effects;
import androidx.media3.transformer.ExportException;
import androidx.media3.transformer.ExportResult;
import androidx.media3.transformer.Transformer;
import com.google.common.collect.ImmutableList;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Slowly zooms and drifts across a background for the length of its scene. */
final class SlowCamera implements MatrixTransformation {
    private final long durationUs;
    private final int index;
    private long startUs = -1;

    SlowCamera(long durationUs, int index) { this.durationUs = durationUs; this.index = index; }

    @Override public Matrix getMatrix(long presentationTimeUs) {
        // Timestamps may run on across scenes, so measure from this scene's first frame.
        if (startUs < 0 || presentationTimeUs < startUs) startUs = presentationTimeUs;
        float t = Math.min(1f, (presentationTimeUs - startUs) / (float) durationUs);
        boolean zoomIn = index % 2 == 0;
        float scale = 1.04f + 0.22f * (zoomIn ? t : 1 - t);
        float drift = (scale - 1) * 0.8f * ((index / 2) % 2 == 0 ? 1 : -1);
        // Cut to a closer framing halfway through longer scenes so the picture changes every few seconds.
        if (durationUs > 4_000_000 && t > 0.5f) scale += 0.18f;
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        // Every third scene tilts up or down instead of panning sideways.
        if (index % 3 == 2) matrix.postTranslate(0, drift * (t - 0.5f));
        else matrix.postTranslate(drift * (t - 0.5f), 0);
        return matrix;
    }
}

/** Each new scene comes up out of the dark for a quarter second, a soft transition between shots. */
final class SceneFade implements RgbMatrix {
    private long startUs = -1;

    @Override public float[] getMatrix(long presentationTimeUs, boolean useHdr) {
        if (startUs < 0 || presentationTimeUs < startUs) startUs = presentationTimeUs;
        float light = Math.min(1f, 0.25f + 0.75f * (presentationTimeUs - startUs) / 250_000f);
        return new float[]{light, 0, 0, 0, 0, light, 0, 0, 0, 0, light, 0, 0, 0, 0, 1};
    }
}

/** Turns scene pictures plus the voice track into an H.264/AAC MP4 on the phone. Blocks; not for the UI thread. */
final class VideoComposer {
    private VideoComposer() {}

    static void compose(Context context, List<File> pictures, File opening, List<? extends BitmapOverlay> captions, List<Long> millis, File voice, File out) throws Exception {
        List<EditedMediaItem> video = new ArrayList<>();
        for (int i = 0; i < pictures.size(); i++) {
            if (i == 0 && opening != null) {
                MediaItem moving = new MediaItem.Builder().setUri(Uri.fromFile(opening))
                        .setClippingConfiguration(new MediaItem.ClippingConfiguration.Builder().setEndPositionMs(millis.get(0)).build())
                        .build();
                video.add(new EditedMediaItem.Builder(moving).setRemoveAudio(true).setEffects(new Effects(ImmutableList.of(), ImmutableList.of(
                        Presentation.createForWidthAndHeight(FrameRenderer.WIDTH, FrameRenderer.HEIGHT, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP),
                        new OverlayEffect(ImmutableList.of(captions.get(0)))))).build());
                continue;
            }
            MediaItem item = new MediaItem.Builder().setUri(Uri.fromFile(pictures.get(i))).setImageDurationMs(millis.get(i)).build();
            List<Effect> picture = new ArrayList<>();
            picture.add(new SlowCamera(millis.get(i) * 1000, i));
            // The first scene stays bright: it is the hook and the thumbnail.
            if (i > 0) picture.add(new SceneFade());
            picture.add(new OverlayEffect(ImmutableList.of(captions.get(i))));
            Effects motion = new Effects(ImmutableList.of(), ImmutableList.copyOf(picture));
            video.add(new EditedMediaItem.Builder(item).setFrameRate(30).setDurationUs(millis.get(i) * 1000)
                    .setEffects(motion).build());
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
