package dev.w0fv1.uclient.client;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.w0fv1.uclient.UserverConfig;
import java.net.ServerSocket;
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
}
