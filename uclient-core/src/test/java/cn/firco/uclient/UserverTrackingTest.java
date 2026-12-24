package cn.firco.uclient;

import cn.firco.base.Result;
import cn.firco.uclient.client.UserverApiClient;
import cn.firco.uclient.dto.TrackBehavior;
import cn.firco.uclient.value.IResponse;
import cn.firco.uclient.value.UserverWebsiteCredential;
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
                Map.of("Authorization", "Bearer site-secret"),
                event)).thenReturn(IResponse.success());

        Result<Void> result = new Userver(config, apiClient).track("page.home.open");

        assertThat(result.isSuccess()).isTrue();
        verify(apiClient).track(
                11L,
                Map.of("Authorization", "Bearer site-secret"),
                event);
    }
}
