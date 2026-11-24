package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import java.time.Duration;
import java.util.Objects;
import org.springframework.cache.CacheManager;

public final class UserverFactory {
    private final String protocol;
    private final String baseUrl;
    private final String apiUrl;
    private final String apiwUrl;
    private final String adminUrl;
    private final String loginPath;
    private final Duration accessTokenValidity;
    private final Duration accessTokenRenewalWindow;
    private final CacheManager cacheManager;

    public UserverFactory(
            String protocol,
            String baseUrl,
            String apiUrl,
            String apiwUrl,
            String adminUrl,
            String loginPath,
            Duration accessTokenValidity,
            Duration accessTokenRenewalWindow,
            CacheManager cacheManager) {
        this.protocol = protocol;
        this.baseUrl = Objects.requireNonNull(baseUrl, "userver baseUrl is required");
        this.apiUrl = apiUrl;
        this.apiwUrl = apiwUrl;
        this.adminUrl = adminUrl;
        this.loginPath = loginPath;
        this.accessTokenValidity = Objects.requireNonNull(
                accessTokenValidity,
                "accessTokenValidity is required");
        this.accessTokenRenewalWindow = Objects.requireNonNull(
                accessTokenRenewalWindow,
                "accessTokenRenewalWindow is required");
        this.cacheManager = Objects.requireNonNull(cacheManager, "cacheManager is required");
    }

    public Userver site(String name, String apiPrefix, String callbackPrefix,
                           UserverWebsiteCredential credential, String signingSecret) {
        return new SpringWebsiteBuilder(name, config().websiteCredential(credential)
                        .userTokenSecret(signingSecret).build(), cacheManager)
                .apiPrefix(apiPrefix)
                .callbackPathPrefix(callbackPrefix)
                .build();
    }

    public UserverConfig.Builder config() {
        return UserverConfig.builder()
                .protocol(protocol)
                .baseUrl(baseUrl)
                .apiUrl(apiUrl)
                .apiwUrl(apiwUrl)
                .adminUrl(adminUrl)
                .loginPath(loginPath)
                .accessTokenValidity(accessTokenValidity)
                .accessTokenRenewalWindow(accessTokenRenewalWindow);
    }
}
