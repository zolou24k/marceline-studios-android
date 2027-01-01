package studio.marceline.app;

import static org.junit.Assert.*;

import android.content.Context;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Runs the real production line on an emulator or phone: pictures, speech, render, QC, library. */
@RunWith(AndroidJUnit4.class)
public class ProductionDeviceTest {
    @Test public void aOneLineIdeaRendersAsSeveralScenes() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ScriptPackage script = Storyboard.plan("a robot who finds a map", "Mystery");
        File video = Studio.produce(context, script, stage -> {});
        assertTrue(video.length() > 10000);
        android.util.Log.i("MarcelineTest", "story: " + Library.info(video).optString("pictures"));
    }

    @Test public void makesARealVideo() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        ScriptPackage script = ScriptPackage.fromText(
                "Welcome to Marceline Studios. This video was made entirely on the phone. The moon is out and the studio is open.");
        StringBuilder stages = new StringBuilder();
        File video = Studio.produce(context, script, stage -> stages.append(stage).append(';'));
        assertTrue(video.length() > 10000);
        assertEquals("pictures;voice;render;quality check;library;", stages.toString());
        assertEquals(script.title, Library.info(video).getString("title"));
        // Shows in the build log which picture source answered on the test device.
        android.util.Log.i("MarcelineTest", Library.info(video).optString("pictures"));
        // The picture must actually move within a scene.
        android.media.MediaMetadataRetriever media = new android.media.MediaMetadataRetriever();
        media.setDataSource(video.getAbsolutePath());
        android.graphics.Bitmap early = media.getFrameAtTime(200_000, android.media.MediaMetadataRetriever.OPTION_CLOSEST);
        android.graphics.Bitmap later = media.getFrameAtTime(2_000_000, android.media.MediaMetadataRetriever.OPTION_CLOSEST);
        media.release();
        assertFalse("picture is frozen", early.sameAs(later));
        Files.copy(video.toPath(), new File(context.getFilesDir(), "device_test.mp4").toPath(), StandardCopyOption.REPLACE_EXISTING);
    }
}
