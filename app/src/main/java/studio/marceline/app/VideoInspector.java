package studio.marceline.app;

import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import java.io.File;

/** Technical QC of a rendered file: readable, right length, has picture and sound, not a blank screen. */
final class VideoInspector {
    private VideoInspector() {}

    static void check(File file, long plannedMillis) throws Exception {
        VideoQualityGate.Report report = new VideoQualityGate().inspect(file);
        if (!report.accepted()) throw new Exception("QC failed: " + report.reason);
        MediaMetadataRetriever media = new MediaMetadataRetriever();
        try {
            media.setDataSource(file.getAbsolutePath());
            if (!"yes".equals(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO))) throw new Exception("QC failed: no picture.");
            if (!"yes".equals(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO))) throw new Exception("QC failed: no sound.");
            long millis = Long.parseLong(media.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            if (Math.abs(millis - plannedMillis) > 1500) throw new Exception("QC failed: length " + millis + " ms, planned " + plannedMillis + " ms.");
            Bitmap frame = media.getFrameAtTime(millis * 500);
            if (frame == null) throw new Exception("QC failed: no readable frame.");
            int first = frame.getPixel(0, 0);
            boolean varied = false;
            for (int x = 0; x < frame.getWidth() && !varied; x += 8)
                for (int y = 0; y < frame.getHeight() && !varied; y += 8) varied = frame.getPixel(x, y) != first;
            frame.recycle();
            if (!varied) throw new Exception("QC failed: blank picture.");
        } finally {
            media.release();
        }
    }
}
