package cn.firco.uclient;

import cn.firco.uclient.value.AiGeneration;

import com.sun.net.httpserver.HttpServer;
import cn.firco.uclient.value.UserverWebsiteCredential;
import cn.firco.uclient.value.UserverAiConnection;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.util.Map;
import cn.firco.uclient.value.AiCapability;
import cn.firco.uclient.dto.AiGenerationRequest;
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

            UserverAiConnection connection = userver.ai().text().connection().getData();
            assertThat(connection.baseUrl()).isEqualTo("https://example.com/api/ai/v1");
            assertThat(connection.apiKey()).isEqualTo("secret-ai-key");
            assertThat(connection.models()).containsExactly("deepseek-flash", "deepseek-pro");
            assertThat(connection.toString()).doesNotContain("secret-ai-key");

            assertThat(userver.ai().text().usage().getData()).satisfies(usage -> {
                assertThat(usage.availableCredits()).isEqualByComparingTo("12.5");
                assertThat(usage.consumedCredits()).isEqualByComparingTo("3.25");
                assertThat(usage.requestCount()).isEqualTo(2);
                assertThat(usage.inputTokens()).isEqualTo(6);
                assertThat(usage.outputTokens()).isEqualTo(4);
                assertThat(usage.reasoningTokens()).isEqualTo(2);
                assertThat(usage.cachedTokens()).isEqualTo(1);
            });
            assertThat(userver.ai().text().usage(YearMonth.of(2026, 11)).isSuccess()).isTrue();
            assertThat(userver.ai().text().usageThisMonth().isSuccess()).isTrue();
            assertThat(calls).containsExactly(
                    "GET /apiw/w/7/ai/connection?type=TEXT Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary?type=TEXT Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary?type=TEXT&month=2026-11 Bearer site-key",
                    "GET /apiw/w/7/ai/usage/summary?type=TEXT&month=" + YearMonth.now(ZoneId.of("Asia/Shanghai")) + " Bearer site-key");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void supportsUnifiedGatewayAndOpenAiErrors() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/ai/v1/", exchange -> {
            assertThat(exchange.getRequestHeaders().getFirst("Authorization")).isEqualTo("Bearer site-key");
            String path = exchange.getRequestURI().getPath();
            int status = 200;
            String data = """
                    {"id":"generation-1","model":"video-1","type":"VIDEO","status":"SUCCEEDED",
                    "output":{"urls":["https://example.com/video.mp4"]},"usage":{"credits":2.5}}
                    """;
            switch (path) {
                case "/api/ai/v1/models" -> data = """
                        {"object":"list","data":[{"id":"text-1","type":"TEXT"},{"id":"video-1","type":"VIDEO","input_schema":{"type":"object"}}]}
                        """;
                case "/api/ai/v1/generations" -> {
                    String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                    assertThat(body).contains("\"model\":\"video-1\"").contains("\"prompt\":\"cat\"").contains("\"callback\":").contains("\"type\":\"VIDEO\"");
                }
                case "/api/ai/v1/generations/missing" -> {
                    assertThat(exchange.getRequestURI().getQuery()).isEqualTo("type=VIDEO");
                    status = 404;
                    data = """
                            {"error":{"code":"AI_TASK_NOT_FOUND","message":"任务不存在"}}
                            """;
                }
                case "/api/ai/v1/generations/generation-1/cancel" ->
                        assertThat(exchange.getRequestMethod()).isEqualTo("POST");
            }
            byte[] response = data.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, response.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(response);
            }
        });
        server.start();
        try {
            Userver userver = new Userver(UserverConfig.builder().protocol("http")
                    .baseUrl("127.0.0.1:" + server.getAddress().getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-key")).build());
            assertThat(userver.ai().text().models().getData()).hasSize(1);
            assertThat(userver.ai().video().models().getData()).hasSize(1);
            assertThat(userver.ai().video().models().getData().getFirst().inputSchema()).containsEntry("type", "object");
            AiGeneration generation = userver.ai().video().generate(new AiGenerationRequest("video-1", Map.of("prompt", "cat"), true)).getData();
            assertThat(generation.id()).isEqualTo("generation-1");
            assertThat(userver.ai().video().generate("video-1", "cat", 1280, 720, 5).isSuccess()).isTrue();
            assertThat(generation.usage().credits()).isEqualByComparingTo("2.5");
            assertThat(userver.ai().video().getGeneration("generation-1").isSuccess()).isTrue();
            assertThat(userver.ai().video().cancelGeneration("generation-1").isSuccess()).isTrue();
            assertThat(userver.ai().video().getGeneration("missing").getCode()).isEqualTo("AI_TASK_NOT_FOUND");
        } finally {
            server.stop(0);
        }
    }
}
