package studio.marceline.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Title, description and upload state stored beside each video in the capsule. */
final class Library {
    static final String NOT_UPLOADED = "", UPLOADING = "uploading", UPLOADED = "uploaded";

    private Library() {}

    static File sidecar(File video) { return new File(video.getPath() + ".json"); }

    static JSONObject info(File video) {
        try {
            return new JSONObject(new String(Files.readAllBytes(sidecar(video).toPath()), StandardCharsets.UTF_8));
        } catch (Exception none) {
            return new JSONObject();
        }
    }

    static synchronized void save(File video, JSONObject info) throws Exception {
        File temp = new File(video.getPath() + ".json.tmp");
        Files.write(temp.toPath(), info.toString().getBytes(StandardCharsets.UTF_8));
        if (!temp.renameTo(sidecar(video))) throw new Exception("Could not save video details.");
    }

    static void describe(File video, ScriptPackage script) throws Exception {
        save(video, new JSONObject().put("title", script.title).put("description", script.description)
                .put("tags", new JSONArray(script.tags)).put("offline_draft", script.offlineDraft)
                .put("created", System.currentTimeMillis()).put("upload", NOT_UPLOADED));
    }

    static List<String> titles(Context context) {
        List<String> titles = new ArrayList<>();
        for (File video : new VideoCapsuleStore(context).listVideos()) {
            String t = info(video).optString("title");
            if (!t.isEmpty()) titles.add(t);
        }
        return titles;
    }
}
