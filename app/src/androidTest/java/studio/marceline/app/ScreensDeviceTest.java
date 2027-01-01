package studio.marceline.app;

import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Opens every full screen and comes back; a crash fails the test. */
@RunWith(AndroidJUnit4.class)
public class ScreensDeviceTest {
    @Test public void everyScreenOpens() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            for (String name : new String[]{"Video library", "View idea desk", "Production jobs", "Simple task list", "Setup", "Research"}) {
                scenario.onActivity(a -> tap(a.getWindow().getDecorView(), name));
                scenario.onActivity(a -> tap(a.getWindow().getDecorView(), "← Back to studio"));
            }
        }
    }

    private static void tap(View root, String label) {
        Button button = find(root, label);
        if (button == null) throw new AssertionError("No button: " + label);
        button.performClick();
    }

    private static Button find(View view, String label) {
        if (view instanceof Button && label.contentEquals(((Button) view).getText())) return (Button) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                Button found = find(group.getChildAt(i), label);
                if (found != null) return found;
            }
        }
        return null;
    }
}
