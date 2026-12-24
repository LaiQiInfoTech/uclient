package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.dto.CreateApiKeyDto;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.w0fv1.uclient.operation.UserverApiKeyOperation;
import java.io.OutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class UserverApiKeyTest {
    @Test
    void siteCanManageApiKeysWithOneBearerCredential() throws Exception {
        CopyOnWriteArrayList<String> calls = new CopyOnWriteArrayList<String>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/apiw/w/7/apikey", exchange -> {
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
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            UserverConfig config = UserverConfig.builder().protocol("http")
                    .baseUrl("127.0.0.1:" + server.getAddress().getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-key")).build();
            UserverApiKeyOperation keys = new Userver(config).keys();

            assertThat(keys.list().getData()).singleElement().satisfies(key -> assertThat(key.key()).isEqualTo("new-key"));
            assertThat(keys.create(new CreateApiKeyDto("cli", null)).getData().uuid()).isEqualTo("key-1");
            assertThat(keys.createUser(42L, new CreateApiKeyDto("delegated", null)).getData().uuid()).isEqualTo("key-1");
            assertThat(keys.rotate("key-1").getData().key()).isEqualTo("new-key");
            assertThat(keys.revoke("key-1").isSuccess()).isTrue();
            assertThat(calls).containsExactly(
                    "GET /apiw/w/7/apikey Bearer site-key",
                    "POST /apiw/w/7/apikey Bearer site-key",
                    "POST /apiw/w/7/apikey/user/42 Bearer site-key",
                    "POST /apiw/w/7/apikey/key-1/rotate Bearer site-key",
                    "DELETE /apiw/w/7/apikey/key-1 Bearer site-key");
        } finally {
            server.stop(0);
        }
    }
}
