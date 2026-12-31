package studio.marceline.app;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Joins the spoken lines into one PCM WAV so pictures and voice stay in step. */
final class WavAudio {
    private WavAudio() {}

    private static final class Pcm {
        int channels, rate, bits;
        byte[] data;
    }

    private static Pcm read(File file) throws IOException {
        byte[] all = Files.readAllBytes(file.toPath());
        if (all.length < 44 || all[0] != 'R' || all[8] != 'W') throw new IOException("Voice file is not a WAV file.");
        ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
        Pcm pcm = new Pcm();
        int at = 12;
        while (at + 8 <= all.length) {
            String id = new String(all, at, 4, "US-ASCII");
            int size = b.getInt(at + 4);
            int body = at + 8;
            if (id.equals("fmt ")) {
                if (b.getShort(body) != 1) throw new IOException("Voice audio is not PCM.");
                pcm.channels = b.getShort(body + 2);
                pcm.rate = b.getInt(body + 4);
                pcm.bits = b.getShort(body + 14);
            } else if (id.equals("data")) {
                // Some speech engines leave the size field empty or too large.
                int length = size <= 0 || size > all.length - body ? all.length - body : size;
                pcm.data = java.util.Arrays.copyOfRange(all, body, body + length);
                break;
            }
            at = body + size + (size & 1);
        }
        if (pcm.data == null || pcm.data.length == 0 || pcm.rate <= 0 || pcm.bits != 16) throw new IOException("Voice file has no usable audio.");
        return pcm;
    }

    /**
     * Writes all parts into one file, padding each with a short pause.
     * Returns how long each part lasts in milliseconds, pause included.
     */
    static List<Long> join(List<File> parts, File out, int pauseMillis, int minMillis) throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        List<Long> durations = new ArrayList<>();
        Pcm first = null;
        for (File part : parts) {
            Pcm pcm = read(part);
            if (first == null) first = pcm;
            else if (pcm.rate != first.rate || pcm.channels != first.channels) throw new IOException("Voice files do not match.");
            int frame = 2 * pcm.channels;
            long frames = pcm.data.length / frame + (long) pcm.rate * pauseMillis / 1000;
            frames = Math.max(frames, (long) pcm.rate * minMillis / 1000);
            byte[] padded = new byte[(int) (frames * frame)];
            System.arraycopy(pcm.data, 0, padded, 0, pcm.data.length / frame * frame);
            data.write(padded);
            durations.add(frames * 1000 / pcm.rate);
        }
        if (first == null) throw new IOException("No voice audio.");
        ByteBuffer h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN);
        h.put("RIFF".getBytes("US-ASCII")).putInt(36 + data.size()).put("WAVEfmt ".getBytes("US-ASCII"));
        h.putInt(16).putShort((short) 1).putShort((short) first.channels).putInt(first.rate);
        h.putInt(first.rate * first.channels * 2).putShort((short) (first.channels * 2)).putShort((short) 16);
        h.put("data".getBytes("US-ASCII")).putInt(data.size());
        try (java.io.OutputStream stream = Files.newOutputStream(out.toPath())) {
            stream.write(h.array());
            data.writeTo(stream);
        }
        return durations;
    }
}
