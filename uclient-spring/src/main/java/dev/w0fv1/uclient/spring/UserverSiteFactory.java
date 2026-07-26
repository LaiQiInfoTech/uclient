package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.UserverConnection;

import java.time.Duration;
import java.util.Objects;

public final class UserverSiteFactory {
    private final String protocol;
    private final String baseUrl;
    private final String apiUrl;
    private final String apiwUrl;
    private final String adminUrl;
    private final String loginPath;
    private final Duration accessTokenValidity;
    private final Duration accessTokenRenewalWindow;

    public UserverSiteFactory(
            String protocol,
            String baseUrl,
            String apiUrl,
            String apiwUrl,
            String adminUrl,
            String loginPath,
            Duration accessTokenValidity,
            Duration accessTokenRenewalWindow) {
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
    }

    public UserverSite site(String name, String connection) {
        return UserverSite.builder(name, config(connection)).build();
    }

    public UserverSite mainSite(String name, String connection) {
        return UserverSite.builder(name, config(connection))
                .apiPrefix("/api/userver")
                .callbackPathPrefix("/userver/callback")
                .build();
    }

    private UserverConfig config(String value) {
        UserverConnection connection = UserverConnection.parse(value);
        return UserverConfig.builder()
                .websiteCredential(connection.websiteCredential())
                .userTokenSecret(connection.userTokenSecret())
                .protocol(protocol)
                .baseUrl(baseUrl)
                .apiUrl(apiUrl)
                .apiwUrl(apiwUrl)
                .adminUrl(adminUrl)
                .loginPath(loginPath)
                .accessTokenValidity(accessTokenValidity)
                .accessTokenRenewalWindow(accessTokenRenewalWindow)
                .build();
    }
}
