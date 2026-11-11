package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.dto.CreateApiKeyDto;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class UserverApiKeyTest {
    @Test
    void siteCanManageApiKeysWithOneBearerCredential() throws Exception {
        var calls = new CopyOnWriteArrayList<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/apiw/w/7/key", exchange -> {
            calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " +
                    exchange.getRequestHeaders().getFirst("Authorization"));
            String key = "{\"uuid\":\"key-1\",\"name\":\"cli\",\"key\":\"new-key\"}";
            String data = switch (exchange.getRequestMethod()) {
                case "GET" -> "[" + key + "]";
                case "DELETE" -> "null";
                default -> key;
            };
            byte[] response = ("{\"code\":\"1\",\"isf\":false,\"data\":" + data + "}").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            try (var output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            var config = UserverConfig.builder().protocol("http")
                    .baseUrl("127.0.0.1:" + server.getAddress().getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-key")).build();
            var keys = new Userver(config).keys();

            assertThat(keys.list().getData()).singleElement().satisfies(key -> assertThat(key.key()).isEqualTo("new-key"));
            assertThat(keys.create(new CreateApiKeyDto("cli", null)).getData().uuid()).isEqualTo("key-1");
            assertThat(keys.rotate("key-1").getData().key()).isEqualTo("new-key");
            assertThat(keys.revoke("key-1").isSuccess()).isTrue();
            assertThat(calls).containsExactly(
                    "GET /apiw/w/7/key Bearer site-key",
                    "POST /apiw/w/7/key Bearer site-key",
                    "POST /apiw/w/7/key/key-1/rotate Bearer site-key",
                    "DELETE /apiw/w/7/key/key-1 Bearer site-key");
        } finally {
            server.stop(0);
        }
    }
}
