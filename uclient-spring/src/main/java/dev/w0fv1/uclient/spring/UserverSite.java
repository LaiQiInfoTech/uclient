package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.client.UserverAdminApiClient;
import dev.w0fv1.uclient.client.UserverApiClient;
import java.net.URI;
import java.util.Objects;

public final class UserverSite extends Userver {
    private final String name;
    private final String apiPrefix;
    private final String callbackPathPrefix;
    private final String publicUserverOrigin;
    private final UserverConfig config;
    private final UserverApiClient apiClient;
    private final UserverAdminApiClient adminApiClient;

    private UserverSite(Builder builder) {
        this(builder, new UserverApiClient(builder.config));
    }

    private UserverSite(Builder builder, UserverApiClient apiClient) {
        super(builder.config, apiClient);
        this.name = builder.name;
        this.apiPrefix = builder.apiPrefix;
        this.callbackPathPrefix = builder.callbackPathPrefix;
        this.publicUserverOrigin = builder.publicUserverOrigin;
        this.config = builder.config;
        this.apiClient = apiClient;
        this.adminApiClient = new UserverAdminApiClient(builder.config);
    }

    public static Builder builder(String name, UserverConfig config) {
        return new Builder(name, config);
    }

    public String name() {
        return name;
    }

    public String apiPrefix() {
        return apiPrefix;
    }

    public String callbackPathPrefix() {
        return callbackPathPrefix;
    }

    public String publicUserverOrigin() {
        return publicUserverOrigin;
    }

    public UserverConfig config() {
        return config;
    }

    public UserverApiClient apiClient() {
        return apiClient;
    }

    public UserverAdminApiClient adminApiClient() {
        return adminApiClient;
    }

    public static final class Builder {
        private final String name;
        private final UserverConfig config;
        private String apiPrefix;
        private String callbackPathPrefix;
        private String publicUserverOrigin;

        private Builder(String name, UserverConfig config) {
            this.name = requireName(name);
            this.config = Objects.requireNonNull(config, "config is required");
            this.apiPrefix = "/api/" + this.name + "/userver";
            this.callbackPathPrefix = this.apiPrefix + "/callback";
        }

        public Builder apiPrefix(String apiPrefix) {
            this.apiPrefix = requirePathPrefix(apiPrefix, "apiPrefix");
            return this;
        }

        public Builder callbackPathPrefix(String callbackPathPrefix) {
            this.callbackPathPrefix = requirePathPrefix(callbackPathPrefix, "callbackPathPrefix");
            return this;
        }

        public Builder publicUserverOrigin(String publicUserverOrigin) {
            this.publicUserverOrigin = requireOrigin(publicUserverOrigin);
            return this;
        }

        public UserverSite build() {
            config.requireWebsiteCredential(name);
            return new UserverSite(this);
        }
    }

    private static String requireName(String value) {
        String name = value == null ? null : value.trim();
        if (name == null || name.isEmpty() || !name.matches("[a-z][a-z0-9-]*")) {
            throw new IllegalArgumentException("site name is invalid");
        }
        return name;
    }

    private static String requirePathPrefix(String value, String field) {
        String path = value == null ? null : value.trim();
        if (path == null || path.isEmpty() || !path.startsWith("/") || path.startsWith("//")
                || path.contains("?") || path.contains("#")) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        while (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    private static String requireOrigin(String value) {
        String origin = value == null ? null : value.trim();
        if (origin == null || origin.isEmpty()) {
            throw new IllegalArgumentException("publicUserverOrigin is invalid");
        }
        URI uri;
        try {
            uri = URI.create(origin);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("publicUserverOrigin is invalid", exception);
        }
        if (!("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                || uri.getRawAuthority() == null
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("publicUserverOrigin is invalid");
        }
        return origin.endsWith("/") ? origin.substring(0, origin.length() - 1) : origin;
    }
}
