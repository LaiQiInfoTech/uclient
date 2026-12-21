package dev.w0fv1.uclient.operation;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.dto.CreateEventLog;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserverEventLogOperationTest {
    @Test
    void logsBusinessAndTransportFailuresWithoutRecordingTheRequest() {
        UserverApiClient apiClient = mock(UserverApiClient.class);
        UserverConfig config = UserverConfig.builder()
                .websiteCredential(new UserverWebsiteCredential(11L, "site-uuid", "site-secret"))
                .userTokenSecret("token-secret")
                .protocol("https")
                .baseUrl("accounts.example.com")
                .build();
        CreateEventLog request = new CreateEventLog("private event title", List.of("private event payload"));
        IOException source = new IOException("upstream socket closed");
        when(apiClient.createEventLog(11L, Map.of("Authorization", "Basic c2l0ZS11dWlkOnNpdGUtc2VjcmV0"), request))
                .thenReturn(IResponse.fail("FORBIDDEN", "写入事件被拒绝"),
                        IResponse.failWithCause("HTTP_ERROR", "连接上游失败", source), IResponse.success());

        Logger logger = (Logger) LoggerFactory.getLogger(UserverEventLogOperation.class);
        ListAppender<ILoggingEvent> events = new ListAppender<>();
        events.start();
        logger.addAppender(events);
        try {
            Userver userver = new Userver(config, apiClient);
            userver.createEventLog(request);
            Result<Void> failed = userver.createEventLog(request);
            assertThat(failed.getCause()).isSameAs(source);
            assertThat(failed.getCode()).isEqualTo("HTTP_ERROR");
            assertThat(failed.getMessage()).contains("连接上游失败");
            assertThat(userver.createEventLog(request).isSuccess()).isTrue();

            assertThat(events.list).hasSize(2);
            assertThat(events.list.get(0).getFormattedMessage()).contains("FORBIDDEN", "写入事件被拒绝");
            assertThat(events.list.get(1).getFormattedMessage()).contains("HTTP_ERROR", "连接上游失败");
            assertThat(events.list.get(1).getThrowableProxy()).isInstanceOf(ch.qos.logback.classic.spi.ThrowableProxy.class);
            assertThat(((ch.qos.logback.classic.spi.ThrowableProxy) events.list.get(1).getThrowableProxy()).getThrowable()).isSameAs(source);
            assertThat(events.list).allSatisfy(event -> assertThat(event.getFormattedMessage())
                    .doesNotContain("private event title", "private event payload", "site-secret", "token-secret"));
        } finally {
            logger.detachAppender(events);
            events.stop();
        }
    }
}
