package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.UserverConnection;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class UserverSiteFactoryTest {
    private final UserverSiteFactory factory = new UserverSiteFactory(
            "https",
            "accounts.example.com",
            "",
            "",
            "",
            "/login",
            Duration.ofHours(48),
            Duration.ofHours(2));
    private final String connection = UserverConnection.of(
            103L,
            "site-uuid",
            "site-secret",
            "token-secret").toJson();

    @Test
    void derivesSubsiteRoutesFromSiteName() {
        UserverSite site = factory.site("foo", connection);

        assertThat(site.apiPrefix()).isEqualTo("/api/foo/userver");
        assertThat(site.callbackPathPrefix()).isEqualTo("/api/foo/userver/callback");
        assertThat(site.config().getWebsiteCredential().getId()).isEqualTo(103L);
    }

    @Test
    void appliesMainSiteRoutesExplicitly() {
        UserverSite site = factory.mainSite("nfirco", connection);

        assertThat(site.apiPrefix()).isEqualTo("/api/userver");
        assertThat(site.callbackPathPrefix()).isEqualTo("/userver/callback");
    }
}
