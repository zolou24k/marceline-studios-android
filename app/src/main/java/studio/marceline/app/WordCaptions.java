package studio.marceline.app;

import android.graphics.Bitmap;
import androidx.media3.effect.BitmapOverlay;
import java.util.List;

/** Large captions that follow the voice, a few words at a time. */
final class WordCaptions extends BitmapOverlay {
    private final List<String> groups;
    private final long spokenUs;
    private long startUs = -1;
    private int shown = -1;
    private Bitmap bitmap;

    WordCaptions(String line, long sceneMillis) {
        groups = Words.groups(line);
        // Each scene ends with a short pause after the voice.
        spokenUs = Math.max(1, sceneMillis - 350) * 1000;
    }

    @Override public Bitmap getBitmap(long presentationTimeUs) {
        if (startUs < 0 || presentationTimeUs < startUs) startUs = presentationTimeUs;
        int now = Words.at(groups, (presentationTimeUs - startUs) / (float) spokenUs);
        if (now != shown) {
            shown = now;
            bitmap = FrameRenderer.words(groups.get(now));
        }
        return bitmap;
    }
}
