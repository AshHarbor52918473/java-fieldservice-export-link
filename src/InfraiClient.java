import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public final class InfraiClient {
    private final HttpClient http;
    private final String key;
    private final String baseUrl;

    public InfraiClient(String key) {
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
        this.key = key;
        this.baseUrl = "https://api.infrai.cc";
    }

    public String call(String method, String path, String body) throws IOException, InterruptedException {
        for (int attempt = 0; attempt < 4; attempt++) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(30))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json")
                    .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            HttpResponse<String> response = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            boolean ok = envelope.contains("\"ok\":true") || envelope.contains("\"ok\": true");
            if (response.statusCode() == 429 && attempt < 3) {
                long delay = retryAfterMillis(response, attempt);
                Thread.sleep(delay);
                continue;
            }
            if (!ok) {
                throw new IOException("Infrai rejected the request: " + envelope);
            }
            if (response.statusCode() >= 500) {
                throw new IOException("Infrai service response: " + response.statusCode());
            }
            return envelope;
        }
        throw new IOException("Request retry limit reached");
    }

    private long retryAfterMillis(HttpResponse<String> response, int attempt) {
        try {
            return Long.parseLong(response.headers().firstValue("Retry-After").orElse("0")) * 1000L;
        } catch (NumberFormatException ignored) {
            return 250L * (1L << attempt);
        }
    }

    public static String json(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.append('"').toString();
    }
}
