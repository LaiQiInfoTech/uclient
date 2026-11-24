package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverFactoryTest {
    private final UserverFactory factory = new UserverFactory(
            "https",
            "accounts.example.com",
            "",
            "",
            "",
            "/login",
            Duration.ofHours(48),
            Duration.ofHours(2),
            new ConcurrentMapCacheManager());
    private final UserverWebsiteCredential credential = new UserverWebsiteCredential(
            103L,
            "site-uuid",
            "site-secret");

    @Test
    void derivesSubsiteRoutesFromSiteName() {
        Userver site = factory.site("foo", "/api/foo/userver", "/api/foo/userver/callback", credential, "token-secret");

        assertThat(site.web().apiPrefix()).isEqualTo("/api/foo/userver");
        assertThat(site.web().callbackPathPrefix()).isEqualTo("/api/foo/userver/callback");
        assertThat(site.config().getWebsiteCredential().getId()).isEqualTo(103L);
    }

    @Test
    void appliesExplicitRoutes() {
        Userver site = factory.site("nfirco", "/api/userver", "/userver/callback", credential, "token-secret");

        assertThat(site.web().apiPrefix()).isEqualTo("/api/userver");
        assertThat(site.web().callbackPathPrefix()).isEqualTo("/userver/callback");
    }

    @Test
    void excludesContentLogPathsWithSpringPathPatterns() {
        Userver site = factory.site("nfirco", "/api/userver", "/userver/callback", credential, "token-secret");
        site.web().addExcludeContentLogPath("/api/clash/node/{nodeKey}/authorization")
                .addExcludeContentLogPath("/internal/**");

        assertThat(site.web().isContentLogPathExcluded(
                "/api/clash/node/0123456789abcdef0123456789abcdef/authorization")).isTrue();
        assertThat(site.web().isContentLogPathExcluded("/internal/jobs/nightly/run")).isTrue();
        assertThat(site.web().isContentLogPathExcluded("/api/clash/node/key/subscription")).isFalse();
        assertThatThrownBy(() -> site.web().addExcludeContentLogPath("api/clash/**"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
