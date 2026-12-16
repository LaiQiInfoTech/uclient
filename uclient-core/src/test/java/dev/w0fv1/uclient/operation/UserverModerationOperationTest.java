package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.moderation.ModerationCompleted;
import dev.w0fv1.uclient.value.moderation.ModerationKind;
import dev.w0fv1.uclient.value.moderation.ModerationResult;
import dev.w0fv1.uclient.value.moderation.ModerationRisk;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class UserverModerationOperationTest {
    @Test
    void leavesTheEventUnconfirmedWithoutListeners() {
        UserverModerationOperation moderation = new UserverModerationOperation(mock(UserverContext.class));
        ModerationCompleted event = new ModerationCompleted(UUID.randomUUID(), null, ModerationKind.TEXT, List.of());
        assertThat(moderation.deliver(event).isFailed()).isTrue();
    }

    @Test
    void checksAndEnqueuesWithoutSendingThresholds() throws Exception {
        try (okhttp3.mockwebserver.MockWebServer server = new okhttp3.mockwebserver.MockWebServer()) {
            server.enqueue(new okhttp3.mockwebserver.MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("{\"code\":\"1\",\"data\":[{\"index\":0,\"riskLevel\":\"HIGH\",\"labels\":[]}],\"isf\":false}"));
            server.enqueue(new okhttp3.mockwebserver.MockResponse().setHeader("Content-Type", "application/json")
                    .setBody("{\"code\":\"1\",\"data\":\"00000000-0000-0000-0000-000000000001\",\"isf\":false}"));
            dev.w0fv1.uclient.Userver userver = new dev.w0fv1.uclient.Userver(dev.w0fv1.uclient.UserverConfig.builder()
                    .protocol("http").baseUrl(server.getHostName() + ":" + server.getPort())
                    .websiteCredential(new dev.w0fv1.uclient.value.UserverWebsiteCredential(7L, "site", "secret")).build());
            assertThat(userver.moderation().check(ModerationKind.TEXT, List.of("test")).getData())
                    .containsExactly(new ModerationResult(0, ModerationRisk.HIGH, List.of(), null));
            assertThat(userver.moderation().push(ModerationKind.IMAGE, List.of("https://example.test/img"), "avatar").getData())
                    .isEqualTo(new UUID(0, 1));
            okhttp3.mockwebserver.RecordedRequest check = server.takeRequest();
            okhttp3.mockwebserver.RecordedRequest push = server.takeRequest();
            assertThat(check.getPath()).isEqualTo("/apiw/w/7/moderation/check");
            assertThat(push.getPath()).isEqualTo("/apiw/w/7/moderation/push");
            assertThat(check.getBody().readUtf8()).contains("\"kind\":\"TEXT\"").doesNotContain("threshold");
            assertThat(push.getBody().readUtf8()).contains("\"businessId\":\"avatar\"").doesNotContain("threshold");
        }
    }

    @Test
    void listenersClassifyEveryItemIndependentlyAndReceiveCorrelation() throws Exception {
        UserverModerationOperation moderation = new UserverModerationOperation(mock(UserverContext.class));
        UUID job = UUID.randomUUID();
        List<String> calls = new ArrayList<>();
        try (AutoCloseable low = moderation.listen(ModerationRisk.LOW,
                    (event, item) -> calls.add(event.businessId() + ":" + item.index()),
                    (event, item) -> calls.add("low pass"),
                    (event, item) -> calls.add(event.jobId() + ":" + item.error()));
             AutoCloseable high = moderation.listen(ModerationRisk.HIGH,
                    (event, item) -> calls.add("high violation"),
                    (event, item) -> calls.add("high pass:" + item.index()),
                    (event, item) -> calls.add("high failure:" + item.index()))) {
            ModerationResult lowRisk = new ModerationResult(0, ModerationRisk.LOW, List.of("ad"), null);
            ModerationResult error = new ModerationResult(1, null, List.of(), "timeout");
            moderation.deliver(new ModerationCompleted(job, "comment", ModerationKind.TEXT, List.of(lowRisk, error)));
            assertThat(lowRisk.isViolation(ModerationRisk.LOW)).isTrue();
            assertThat(error.isViolation(ModerationRisk.LOW)).isFalse();
        }
        assertThat(calls).containsExactly("comment:0", job + ":timeout", "high pass:0", "high failure:1");
    }
}
