package dev.w0fv1.uclient;

import dev.w0fv1.uclient.value.UserverSiteCredentials;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import okhttp3.HttpUrl;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;

import java.io.Serializable;
import java.time.Duration;
import java.util.Objects;
import java.util.function.Supplier;

public final class UserverConfig implements Serializable {
    private final UserverWebsiteCredential websiteCredential;
    private final String userTokenSecret;
    private transient volatile Supplier<UserverSiteCredentials> credentialsSupplier;
    private volatile UserverSiteCredentials resolvedCredentials;
    private final String protocol;
    private final String baseUrl;
    private final HttpUrl host;
    private final HttpUrl apiUrl;
    private final HttpUrl apiwUrl;
    private final HttpUrl adminUrl;
    private final String loginPath;
    private final Duration accessTokenValidity;
    private final Duration accessTokenRenewalWindow;

    private UserverConfig(Builder builder) {
        if (builder.websiteCredential != null && !builder.websiteCredential.isValid()) {
            throw new IllegalArgumentException("websiteCredential is invalid");
        }
        this.websiteCredential = builder.websiteCredential;
        this.userTokenSecret = StringUtils.trimToNull(builder.userTokenSecret);
        this.credentialsSupplier = builder.credentialsSupplier;
        if (credentialsSupplier != null && (websiteCredential != null || userTokenSecret != null)) {
            throw new IllegalArgumentException("Choose either supplied or explicit Userver site credentials");
        }
        this.protocol = Objects.requireNonNull(StringUtils.trimToNull(builder.protocol), "protocol is required");
        this.baseUrl = Objects.requireNonNull(StringUtils.trimToNull(builder.baseUrl), "baseUrl is required");
        this.host = HttpUrl.parse(protocol + "://" + baseUrl);
        if (host == null || !"/".equals(host.encodedPath()) || host.query() != null || host.fragment() != null) {
            throw new IllegalArgumentException("Invalid userver host: " + protocol + "://" + baseUrl);
        }

        String configuredApiUrl = StringUtils.trimToNull(builder.apiUrl);
        HttpUrl parsedApiUrl = null;
        if (configuredApiUrl != null) {
            parsedApiUrl = HttpUrl.get(configuredApiUrl);
        }
        this.apiUrl = parsedApiUrl;
        String configuredApiwUrl = StringUtils.trimToNull(builder.apiwUrl);
        HttpUrl parsedApiwUrl = null;
        if (configuredApiwUrl != null) {
            parsedApiwUrl = HttpUrl.get(configuredApiwUrl);
        }
        this.apiwUrl = parsedApiwUrl;
        String configuredAdminUrl = StringUtils.trimToNull(builder.adminUrl);
        HttpUrl parsedAdminUrl = null;
        if (configuredAdminUrl != null) {
            parsedAdminUrl = HttpUrl.get(configuredAdminUrl);
        }
        this.adminUrl = parsedAdminUrl;

        String configuredLoginPath = StringUtils.defaultIfBlank(StringUtils.trimToNull(builder.loginPath), "/login");
        HttpUrl loginUrl = host.resolve(configuredLoginPath);
        if (loginUrl == null || !host.scheme().equals(loginUrl.scheme()) || !host.host().equals(loginUrl.host()) || host.port() != loginUrl.port()) {
            throw new IllegalArgumentException("Invalid userver loginPath: " + configuredLoginPath);
        }
        this.loginPath = loginUrl.encodedPath();
        this.accessTokenValidity = requirePositive(
                builder.accessTokenValidity,
                "accessTokenValidity");
        this.accessTokenRenewalWindow = requirePositive(
                builder.accessTokenRenewalWindow,
                "accessTokenRenewalWindow");
        if (accessTokenRenewalWindow.compareTo(accessTokenValidity) >= 0) {
            throw new IllegalArgumentException("accessTokenRenewalWindow must be shorter than accessTokenValidity");
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public UserverWebsiteCredential getWebsiteCredential() {
        UserverSiteCredentials credentials = resolveCredentials();
        return credentials == null ? websiteCredential : credentials.websiteCredential();
    }

    public String getUserTokenSecret() {
        UserverSiteCredentials credentials = resolveCredentials();
        return credentials == null ? userTokenSecret : credentials.userTokenSecret();
    }

    private UserverSiteCredentials resolveCredentials() {
        if (credentialsSupplier != null) {
            synchronized (this) {
                if (credentialsSupplier != null) {
                    resolvedCredentials = Objects.requireNonNull(credentialsSupplier.get(), "Userver site credentials are required");
                    credentialsSupplier = null;
                }
            }
        }
        return resolvedCredentials;
    }

    public String getProtocol() {
        return protocol;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public String getLoginPath() {
        return loginPath;
    }

    public Duration getAccessTokenValidity() {
        return accessTokenValidity;
    }

    public Duration getAccessTokenRenewalWindow() {
        return accessTokenRenewalWindow;
    }

    public String getHost() {
        return Strings.CS.removeEnd(host.toString(), "/");
    }

    public String getApiUrl() {
        if (apiUrl == null) {
            return getHost() + "/api";
        }
        return Strings.CS.removeEnd(apiUrl.toString(), "/");
    }

    public String getApiwUrl() {
        if (apiwUrl == null) {
            return getHost() + "/apiw";
        }
        return Strings.CS.removeEnd(apiwUrl.toString(), "/");
    }

    public String getAdminUrl() {
        if (adminUrl == null) {
            return getHost() + "/apim";
        }
        return Strings.CS.removeEnd(adminUrl.toString(), "/");
    }

    public void requireWebsiteCredential(String siteName) {
        if (credentialsSupplier == null && resolvedCredentials == null && (websiteCredential == null || userTokenSecret == null)) {
            throw new IllegalStateException(siteName + " userver credential is incomplete");
        }
    }

    public static final class Builder {
        private UserverWebsiteCredential websiteCredential;
        private String userTokenSecret;
        private Supplier<UserverSiteCredentials> credentialsSupplier;
        private String protocol = "https";
        private String baseUrl;
        private String apiUrl;
        private String apiwUrl;
        private String adminUrl;
        private String loginPath = "/login";
        private Duration accessTokenValidity = Duration.ofHours(48);
        private Duration accessTokenRenewalWindow = Duration.ofHours(2);

        public Builder websiteCredential(UserverWebsiteCredential websiteCredential) {
            this.websiteCredential = websiteCredential;
            return this;
        }

        public Builder userTokenSecret(String userTokenSecret) {
            this.userTokenSecret = userTokenSecret;
            return this;
        }

        public Builder credentialsSupplier(Supplier<UserverSiteCredentials> credentialsSupplier) {
            this.credentialsSupplier = Objects.requireNonNull(credentialsSupplier, "credentialsSupplier is required");
            return this;
        }

        public Builder protocol(String protocol) {
            this.protocol = protocol;
            return this;
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder apiUrl(String apiUrl) {
            this.apiUrl = apiUrl;
            return this;
        }

        public Builder apiwUrl(String apiwUrl) {
            this.apiwUrl = apiwUrl;
            return this;
        }

        public Builder adminUrl(String adminUrl) {
            this.adminUrl = adminUrl;
            return this;
        }

        public Builder loginPath(String loginPath) {
            this.loginPath = loginPath;
            return this;
        }

        public Builder accessTokenValidity(Duration accessTokenValidity) {
            this.accessTokenValidity = accessTokenValidity;
            return this;
        }

        public Builder accessTokenRenewalWindow(Duration accessTokenRenewalWindow) {
            this.accessTokenRenewalWindow = accessTokenRenewalWindow;
            return this;
        }

        public UserverConfig build() {
            return new UserverConfig(this);
        }
    }

    private static Duration requirePositive(Duration value, String field) {
        Objects.requireNonNull(value, field + " is required");
        if (value.isZero() || value.isNegative()) {
            throw new IllegalArgumentException(field + " must be positive");
        }
        return value;
    }
}
