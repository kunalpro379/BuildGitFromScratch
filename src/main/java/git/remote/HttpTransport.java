package git.remote;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Git Smart HTTP transport client using Java's built-in HttpClient.
 */
public final class HttpTransport {
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    public Map<String, String> discoverRefs(String repoUrl) throws IOException, InterruptedException {
        String base = repoUrl.endsWith("/") ? repoUrl.substring(0, repoUrl.length() - 1) : repoUrl;
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/info/refs?service=git-upload-pack"))
                .GET()
                .build();
        HttpResponse<byte[]> resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() != 200) {
            throw new IOException("HTTP " + resp.statusCode() + " discovering refs from " + repoUrl);
        }

        Map<String, String> refs = new LinkedHashMap<>();
        String body = new String(resp.body(), StandardCharsets.UTF_8);
        for (String line : body.split("\n")) {
            if (line.contains("refs/") || line.contains("HEAD")) {
                int idx = line.indexOf("0");
                // Find 40-char hex SHA-1
                for (int i = 0; i <= line.length() - 40; i++) {
                    String sub = line.substring(i, i + 40);
                    if (sub.matches("[0-9a-f]{40}") && i + 41 < line.length() && line.charAt(i + 40) == ' ') {
                        String refPart = line.substring(i + 41).split("\0")[0].trim();
                        refs.put(refPart, sub);
                        break;
                    }
                }
            }
        }
        return refs;
    }

    public byte[] fetchPackfile(String repoUrl, String wantSha1) throws IOException, InterruptedException {
        String base = repoUrl.endsWith("/") ? repoUrl.substring(0, repoUrl.length() - 1) : repoUrl;
        String wantLine = pktLine("want " + wantSha1 + "\n");
        String body = wantLine + "0000" + pktLine("done\n");

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(base + "/git-upload-pack"))
                .header("Content-Type", "application/x-git-upload-pack-request")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();
        HttpResponse<byte[]> resp = client.send(req, HttpResponse.BodyHandlers.ofByteArray());
        if (resp.statusCode() != 200) {
            throw new IOException("HTTP " + resp.statusCode() + " fetching packfile from " + repoUrl);
        }

        byte[] raw = resp.body();
        // Locate "PACK" magic header
        for (int i = 0; i <= raw.length - 4; i++) {
            if (raw[i] == 'P' && raw[i + 1] == 'A' && raw[i + 2] == 'C' && raw[i + 3] == 'K') {
                return Arrays.copyOfRange(raw, i, raw.length);
            }
        }
        throw new IOException("No PACK data found in server response");
    }

    private static String pktLine(String payload) {
        int len = payload.length() + 4;
        return String.format("%04x%s", len, payload);
    }
}
