package studio.marceline.app;

import android.content.Context;
import org.json.JSONObject;
import java.io.File;

/** Every upload goes through here, one at a time, so nothing is sent twice. */
final class Publisher {
    private Publisher() {}

    static synchronized String youtube(Context context, File video) throws Exception {
        return YouTube.upload(video, YouTube.silentToken(context), YouTube.privacy(context));
    }

    static synchronized String facebook(Context context, File video) throws Exception {
        return new Facebook(context).upload(video);
    }

    /** Whether unattended posting may send this video: written by the AI, for this lane, not yet sent. */
    static boolean waiting(JSONObject info, String lane) {
        return info.has("title") && !info.optBoolean("offline_draft")
                && lane.equals(info.optString("lane", Lanes.YOUTUBE))
                && Library.NOT_UPLOADED.equals(info.optString(Lanes.FACEBOOK.equals(lane) ? "fb_upload" : "upload"));
    }

    /** Sends the next waiting video of a lane; false when there is none. */
    static synchronized boolean next(Context context, String lane) throws Exception {
        for (File video : new VideoCapsuleStore(context).listVideos()) {
            JSONObject info = Library.info(video);
            if (!waiting(info, lane)) continue;
            if (Lanes.FACEBOOK.equals(lane)) facebook(context, video);
            else youtube(context, video);
            Autopilot.note(context, "Posted to " + lane + ": " + info.optString("title"));
            return true;
        }
        return false;
    }
}
