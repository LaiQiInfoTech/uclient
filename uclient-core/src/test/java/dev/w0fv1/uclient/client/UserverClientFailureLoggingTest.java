package dev.w0fv1.uclient.client;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.w0fv1.uclient.UserverConfig;
import java.net.ServerSocket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.value.IResponse;
import tools.jackson.core.JacksonException;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import static org.assertj.core.api.Assertions.assertThat;

class UserverClientFailureLoggingTest {
    @Test
    void refusedConnectionsRemainFailuresAndPreserveTheirThrowableInLogs() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        UserverConfig config = UserverConfig.builder().protocol("http").baseUrl("127.0.0.1:" + port).build();
        Logger publicLog = (Logger) LoggerFactory.getLogger(UserverApiClient.class);
        Logger adminLog = (Logger) LoggerFactory.getLogger(UserverAdminApiClient.class);
        ListAppender<ILoggingEvent> events = new ListAppender<ILoggingEvent>();
        events.start();
        publicLog.addAppender(events);
        adminLog.addAppender(events);
        try {
            assertThat(new UserverApiClient(config).getUserInfo(1L, "test-user", Map.of()).isFailed()).isTrue();
            assertThat(new UserverAdminApiClient(config).getStats("test").isFailed()).isTrue();
            assertThat(events.list).hasSize(2).allSatisfy(event -> assertThat(event.getThrowableProxy()).isNotNull());
        } finally {
            publicLog.detachAppender(events);
            adminLog.detachAppender(events);
        }
    }

    @Test
    void malformedHttpFailurePreservesStatusAndParserCauseWithoutExposingResponseBody() throws Exception {
        String body = "<html>private upstream details</html>";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(502, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
        try {
            UserverConfig config = UserverConfig.builder().protocol("http")
                    .baseUrl("127.0.0.1:" + server.getAddress().getPort()).build();
            for (IResponse<?> failure : new IResponse<?>[] {
                    new UserverApiClient(config).getUserInfo(1L, "test-user", Map.of()),
                    new UserverAdminApiClient(config).getStats("test") }) {
                assertThat(failure.isFailed()).isTrue();
                assertThat(failure.getCode()).isEqualTo("502");
                assertThat(failure.getMsg()).doesNotContain(body);
                assertThat(failure.getCause()).isInstanceOf(UserverResponseDecoder.InvalidResponse.class);
                UserverResponseDecoder.InvalidResponse diagnostics =
                        (UserverResponseDecoder.InvalidResponse) failure.getCause();
                assertThat(diagnostics.responseBody()).isEqualTo(body);
                assertThat(diagnostics.toString()).doesNotContain(body);
                assertThat(diagnostics.getCause()).isInstanceOf(JacksonException.class);
            }
        } finally {
            server.stop(0);
        }
    }
}
