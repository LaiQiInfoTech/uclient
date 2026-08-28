package dev.w0fv1.uclient;

import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverWalletTransferTest {
    @Test
    void transfersAUserRequestThroughTheAuthenticatedWebsite() {
        UserverApiClient apiClient = mock(UserverApiClient.class);
        UserverConfig config = UserverConfig.builder()
                .websiteCredential(new UserverWebsiteCredential(11L, "site-uuid", "site-secret"))
                .userTokenSecret("token-secret")
                .protocol("https")
                .baseUrl("accounts.example.com")
                .build();
        UserverWalletTransferRequest transfer = new UserverWalletTransferRequest();
        when(apiClient.transferWebsiteUserRequestIfSufficient(
                11L,
                Map.of("Website-Uuid", "site-uuid", "Website-Secret", "site-secret"),
                "transfer-one")).thenReturn(IResponse.success(transfer));

        Result<UserverWalletTransferRequest> result = new Userver(config, apiClient)
                .transferWebsiteUserRequestIfSufficient("transfer-one");

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isSameAs(transfer);
        verify(apiClient).transferWebsiteUserRequestIfSufficient(
                11L,
                Map.of("Website-Uuid", "site-uuid", "Website-Secret", "site-secret"),
                "transfer-one");
    }
}
