package studio.marceline.app;

import android.content.Context;
import java.io.File;
import java.util.LinkedHashSet;
import java.util.Set;

/** Paints each scene with the first free source that works: Cloudflare, then AI Horde, then drawn art. */
final class Pictures {
    private final Context context;
    private final Cloudflare cloudflare;
    private final long hordeUntil = System.currentTimeMillis() + 5 * 60 * 1000L;
    private final Set<String> used = new LinkedHashSet<>();
    private String problem = "";

    Pictures(Context context) {
        this.context = context;
        cloudflare = new Cloudflare(context);
    }

    /** True when an AI made the picture. */
    boolean paint(ScriptPackage script, int index, File out) throws Exception {
        String visual = script.scenes.get(index).visual;
        if (cloudflare.isConnected() && !Rest.resting(context, "cloudflare")) {
            try {
                cloudflare.picture(visual, out);
                used.add("Cloudflare");
                return true;
            } catch (Exception error) {
                problem = "Cloudflare: " + error.getMessage();
                Rest.rest(context, "cloudflare", error.getMessage());
            }
        }
        long left = hordeUntil - System.currentTimeMillis();
        if (left > 15000 && !Rest.resting(context, "horde")) {
            try {
                Horde.picture(visual + Looks.picturePrompt(Looks.style(context)), out, Math.min(left, 100000));
                used.add("AI Horde");
                return true;
            } catch (Exception error) {
                problem = "AI Horde: " + error.getMessage();
                Rest.rest(context, "horde", error.getMessage());
            }
        }
        FrameRenderer.background(script, index, out);
        used.add("drawn art");
        return false;
    }

    String note() {
        return "Pictures: " + String.join(", ", used) + (used.contains("drawn art") && !problem.isEmpty() ? " (" + ScriptPackage.shorten(problem, 160) + ")" : "");
    }
}
