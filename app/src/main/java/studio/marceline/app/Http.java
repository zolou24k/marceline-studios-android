package studio.marceline.app;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Small HTTP helper. Plain HTTP is accepted only for this phone itself (BMO running in Termux). */
final class Http {
    private Http() {}

    static boolean isAllowed(String address) {
        if (address == null) return false;
        return address.matches("(?i)^https://[^\\s/]+.*") || address.matches("(?i)^http://(127\\.0\\.0\\.1|localhost)(:\\d+)?(/.*)?$");
    }

    static String request(String method, String address, String bearer, String json) throws Exception {
        if (!isAllowed(address)) throw new IllegalArgumentException("Use an https:// address, or http://127.0.0.1 for this phone.");
        HttpURLConnection c = (HttpURLConnection) new URL(address).openConnection();
        try {
            c.setRequestMethod(method);
            c.setConnectTimeout(15000);
            c.setReadTimeout(90000);
            c.setInstanceFollowRedirects(false);
            c.setRequestProperty("Accept", "application/json, application/rss+xml, text/xml");
            if (bearer != null && !bearer.isEmpty()) c.setRequestProperty("Authorization", "Bearer " + bearer);
            if (json != null) {
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = c.getOutputStream()) { out.write(json.getBytes(StandardCharsets.UTF_8)); }
            }
            int status = c.getResponseCode();
            String body = read(status >= 200 && status < 300 ? c.getInputStream() : c.getErrorStream());
            if (status < 200 || status >= 300) {
                throw new Exception("Server returned HTTP " + status + (body.isEmpty() ? "" : ": " + body.substring(0, Math.min(300, body.length()))));
            }
            return body;
        } finally {
            c.disconnect();
        }
    }

    static String read(InputStream stream) throws Exception {
        if (stream == null) return "";
        try (InputStream in = stream; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                out.write(buffer, 0, n);
                if (out.size() > 2_000_000) break;
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
