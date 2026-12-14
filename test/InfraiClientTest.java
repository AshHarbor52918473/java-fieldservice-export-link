import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;

public final class InfraiClientTest {
    public static void main(String[] args) throws Exception {
        String escaped = InfraiClient.json("a\n\r\t\b\f\u0000\"\\z");
        if (!escaped.equals("\"a\\u000a\\u000d\\u0009\\u0008\\u000c\\u0000\\\"\\\\z\"")) {
            throw new AssertionError("Invalid JSON escaping: " + escaped);
        }
        AtomicInteger requests = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/retry", exchange -> {
            boolean retry = requests.incrementAndGet() == 1;
            byte[] body = (retry ? "{\"ok\":false,\"error\":\"rate limited\"}" : "{\"ok\":true}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Retry-After", "0");
            exchange.sendResponseHeaders(retry ? 429 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            InfraiClient client = new InfraiClient("test-key");
            Field baseUrl = InfraiClient.class.getDeclaredField("baseUrl");
            baseUrl.setAccessible(true);
            baseUrl.set(client, "http://127.0.0.1:" + server.getAddress().getPort());
            if (!client.call("POST", "/retry", "{}").equals("{\"ok\":true}") || requests.get() != 2) {
                throw new AssertionError("429 error envelope was not retried");
            }
        } finally {
            server.stop(0);
        }
        System.out.println("JSON escaping and HTTP 429 retry passed");
    }
}
