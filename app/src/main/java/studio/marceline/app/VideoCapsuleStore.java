package studio.marceline.app;

import android.content.Context;
import android.net.Uri;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Private, app-scoped catalog for finished video assets. Does not upload or publish media. */
public final class VideoCapsuleStore {
    public static final int TARGET_CAPACITY = 4000;
    private final File directory;

    public VideoCapsuleStore(Context context) {
        directory = new File(context.getFilesDir(), "video_capsule");
        if (!directory.exists()) directory.mkdirs();
    }

    public File getDirectory() { return directory; }

    public List<File> listVideos() {
        File[] files = directory.listFiles((dir, name) -> {
            String lower = name.toLowerCase(java.util.Locale.ROOT);
            return lower.endsWith(".mp4") || lower.endsWith(".mov") || lower.endsWith(".webm") || lower.endsWith(".m4v");
        });
        ArrayList<File> result = new ArrayList<>();
        if (files != null) for (File file : files) if (file.isFile() && file.length() > 0) result.add(file);
        Collections.sort(result, Comparator.comparing(File::getName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    public long totalBytes() {
        long total = 0;
        for (File file : listVideos()) total += file.length();
        return total;
    }

    public File importVideo(Context context, Uri source, String suggestedName) throws IOException {
        List<File> current = listVideos();
        if (current.size() >= TARGET_CAPACITY) throw new IOException("Capsule reached its 4,000-video target.");
        String name = sanitize(suggestedName);
        if (!(name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".webm") || name.endsWith(".m4v"))) {
            name += ".mp4";
        }
        File destination = new File(directory, name);
        int suffix = 2;
        while (destination.exists()) {
            String base = name.substring(0, name.lastIndexOf('.'));
            String ext = name.substring(name.lastIndexOf('.'));
            destination = new File(directory, base + "_" + suffix++ + ext);
        }
        try (InputStream input = context.getContentResolver().openInputStream(source);
             OutputStream output = new FileOutputStream(destination)) {
            if (input == null) throw new IOException("Could not open the selected video.");
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
        } catch (IOException error) {
            destination.delete();
            throw error;
        }
        if (destination.length() == 0) {
            destination.delete();
            throw new IOException("Selected file was empty.");
        }
        return destination;
    }

    private String sanitize(String input) {
        String value = input == null ? "video" : input.replaceAll("[^A-Za-z0-9._-]", "_");
        value = value.replaceAll("_+", "_");
        if (value.isEmpty() || value.equals(".") || value.equals("..")) value = "video";
        return value.length() > 100 ? value.substring(value.length() - 100) : value;
    }
}
