package dev.w0fv1.uclient;

import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.dto.TrackBehavior;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverTrackingTest {
    @Test
    void tracksAStableBehaviorKeyWithWebsiteCredentials() {
        UserverApiClient apiClient = mock(UserverApiClient.class);
        UserverConfig config = UserverConfig.builder()
                .websiteCredential(new UserverWebsiteCredential(11L, "site-uuid", "site-secret"))
                .userTokenSecret("token-secret")
                .protocol("https")
                .baseUrl("accounts.example.com")
                .build();
        TrackBehavior event = new TrackBehavior("page.home.open");
        when(apiClient.track(
                11L,
                Map.of("Website-Uuid", "site-uuid", "Website-Secret", "site-secret"),
                event)).thenReturn(IResponse.success());

        Result<Void> result = new Userver(config, apiClient).track("page.home.open");

        assertThat(result.isSuccess()).isTrue();
        verify(apiClient).track(
                11L,
                Map.of("Website-Uuid", "site-uuid", "Website-Secret", "site-secret"),
                event);
    }
}
