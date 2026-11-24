package dev.w0fv1.uclient;

import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UthreadTest {
    @Test
    void bindingNeedsNoRequestAndCreationPreservesFailure() {
        Userver site = new Userver(UserverConfig.builder().protocol("http").baseUrl("localhost")
                .websiteCredential(new UserverWebsiteCredential(7L, "site", "api-key")).build());
        org.assertj.core.api.Assertions.assertThat(site.uthread("topic").uuid()).isEqualTo("topic");
        assertThatThrownBy(() -> site.createUthread(null)).isInstanceOf(UserverException.class);
    }
}
