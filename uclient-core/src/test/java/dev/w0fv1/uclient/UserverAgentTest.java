package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import dev.w0fv1.uclient.operation.UserverAgentOperation;
import java.io.OutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class UserverAgentTest {
    @Test
    void siteKeyAuthenticatesTheRequestAndAgentTokenIsPassedInTheBody() throws Exception {
        AtomicReference<String> request = new AtomicReference<String>();
        AtomicReference<String> authorization = new AtomicReference<String>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/apiw/w/7/agent/authenticate", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            request.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] response = """
                    {"code":"1","isf":false,"data":{"uuid":"agent-id","ownerAccessId":"owner","websiteId":7,
                    "name":"agent","permission":"READ_ONLY"}}
                    """.getBytes(StandardCharsets.UTF_8);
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
            UserverAgentOperation agents = new Userver(config).agents();

            assertThat(agents.authenticate("agent-key").isFailed()).isTrue();
            assertThat(request.get()).isNull();
            assertThat(agents.authenticate("Bearer agent-key").getData().uuid()).isEqualTo("agent-id");
            assertThat(authorization.get()).isEqualTo("Basic c2l0ZTpzaXRlLWtleQ==");
            assertThat(JsonMapper.shared().readTree(request.get()).path("token").asText()).isEqualTo("agent-key");
        } finally {
            server.stop(0);
        }
    }
}
