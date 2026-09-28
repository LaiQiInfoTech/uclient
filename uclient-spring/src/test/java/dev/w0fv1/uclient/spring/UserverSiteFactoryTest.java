package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.UserverConnection;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverSiteFactoryTest {
    private final UserverSiteFactory factory = new UserverSiteFactory(
            "https",
            "accounts.example.com",
            "",
            "",
            "",
            "/login",
            Duration.ofHours(48),
            Duration.ofHours(2),
            new ConcurrentMapCacheManager());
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
        assertThat(UserverSite.userInfoCacheName("foo"))
                .isEqualTo("foo.userver.user-info");
        assertThat(UserverSite.responseAttachmentCacheName("foo"))
                .isEqualTo("foo.userver.response-attachment");
    }

    @Test
    void appliesMainSiteRoutesExplicitly() {
        UserverSite site = factory.mainSite("nfirco", connection);

        assertThat(site.apiPrefix()).isEqualTo("/api/userver");
        assertThat(site.callbackPathPrefix()).isEqualTo("/userver/callback");
        assertThat(site.mainSite()).isTrue();
    }

    @Test
    void excludesContentLogPathsWithSpringPathPatterns() {
        UserverSite site = factory.mainSite("nfirco", connection)
                .addExcludeContentLogPath("/api/clash/node/{nodeKey}/authorization")
                .addExcludeContentLogPath("/internal/**");

        assertThat(site.isContentLogPathExcluded(
                "/api/clash/node/0123456789abcdef0123456789abcdef/authorization")).isTrue();
        assertThat(site.isContentLogPathExcluded("/internal/jobs/nightly/run")).isTrue();
        assertThat(site.isContentLogPathExcluded("/api/clash/node/key/subscription")).isFalse();
        assertThatThrownBy(() -> site.addExcludeContentLogPath("api/clash/**"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
