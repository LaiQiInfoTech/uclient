package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.UserverAiConnection;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class UserverAiTest {
    @Test
    void queriesConnectionAndUsageForAuthenticatedSite() throws Exception {
        CopyOnWriteArrayList<String> calls = new CopyOnWriteArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/apiw/w/7/ai/", exchange -> {
            calls.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " " +
                    exchange.getRequestHeaders().getFirst("Authorization"));
            String data = """
                    {"availableCredits":12.5,"consumedCredits":3.25,"requestCount":2,
                    "inputTokens":6,"outputTokens":4,"reasoningTokens":2,"cachedTokens":1}
                    """;
            if (exchange.getRequestURI().getPath().endsWith("/connection")) {
                data = """
                        {"baseUrl":"https://example.com/api/ai/v1","apiKey":"secret-ai-key",
                        "models":["deepseek-flash","deepseek-pro"]}
                        """;
            }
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
            Userver userver = new Userver(config);

            UserverAiConnection connection = userver.ai().connection().getData();
            assertThat(connection.baseUrl()).isEqualTo("https://example.com/api/ai/v1");
            assertThat(connection.apiKey()).isEqualTo("secret-ai-key");
            assertThat(connection.models()).containsExactly("deepseek-flash", "deepseek-pro");
            assertThat(connection.toString()).doesNotContain("secret-ai-key");

            assertThat(userver.ai().usage().getData()).satisfies(usage -> {
                assertThat(usage.availableCredits()).isEqualByComparingTo("12.5");
                assertThat(usage.consumedCredits()).isEqualByComparingTo("3.25");
                assertThat(usage.requestCount()).isEqualTo(2);
                assertThat(usage.inputTokens()).isEqualTo(6);
                assertThat(usage.outputTokens()).isEqualTo(4);
                assertThat(usage.reasoningTokens()).isEqualTo(2);
                assertThat(usage.cachedTokens()).isEqualTo(1);
            });
            assertThat(userver.ai().usage(YearMonth.of(2026, 11)).isSuccess()).isTrue();
            assertThat(userver.ai().usageThisMonth().isSuccess()).isTrue();
            assertThat(calls).containsExactly(
                    "GET /apiw/w/7/ai/connection Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary?month=2026-11 Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary?month=" + YearMonth.now(ZoneId.of("Asia/Shanghai")) + " Bearer site-key");
        } finally {
            server.stop(0);
        }
    }
}
