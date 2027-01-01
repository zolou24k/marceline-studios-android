package studio.marceline.app;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import java.io.File;
import java.util.List;

/** Technical QC of a rendered file: readable, right length, has picture and sound, not a blank screen. */
final class VideoInspector {
    private VideoInspector() {}

    static void check(File file, List<Long> sceneMillis) throws Exception {
        long plannedMillis = 0;
        for (long m : sceneMillis) plannedMillis += m;
        VideoQualityGate.Report report = new VideoQualityGate().inspect(file);
        if (!report.accepted()) throw new Exception("QC failed: " + report.reason);
        MediaMetadataRetriever media = new MediaMetadataRetriever();
        try {
            media.setDataSource(file.getAbsolutePath());
            if (!"yes".equals(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO))) throw new Exception("QC failed: no picture.");
            if (!"yes".equals(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO))) throw new Exception("QC failed: no sound.");
            long millis = Long.parseLong(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            if (Math.abs(millis - plannedMillis) > 1500) throw new Exception("QC failed: length " + millis + " ms, planned " + plannedMillis + " ms.");
            // Look at the middle of every scene, so one broken picture cannot slip through.
            long start = 0;
            for (int i = 0; i < sceneMillis.size(); i++) {
                Bitmap frame = media.getFrameAtTime((start + sceneMillis.get(i) / 2) * 1000, MediaMetadataRetriever.OPTION_CLOSEST);
                start += sceneMillis.get(i);
                if (frame == null) throw new Exception("QC failed: scene " + (i + 1) + " has no readable frame.");
                int first = frame.getPixel(0, 0);
                boolean varied = false;
                // The captions sit over the picture, so only the top third is judged.
                for (int x = 0; x < frame.getWidth() && !varied; x += 8)
                    for (int y = 0; y < frame.getHeight() / 3 && !varied; y += 8) varied = frame.getPixel(x, y) != first;
                frame.recycle();
                if (!varied) throw new Exception("QC failed: scene " + (i + 1) + " is blank.");
            }
        } finally {
            media.release();
        }
    }
}
