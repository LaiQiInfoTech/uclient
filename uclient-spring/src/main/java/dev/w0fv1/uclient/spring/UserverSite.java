package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.client.UserverAdminApiClient;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.value.ResponseAttachment;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverUserInfo;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class UserverSite extends Userver {
    private static final List<PathPattern> DEFAULT_CONTENT_LOG_EXCLUSIONS = List.of(
            "/apiw/**",
            "/apim/**",
            "/static/**",
            "/assets/**",
            "/VAADIN/**",
            "/favicon.ico",
            "/ping",
            "/health").stream().map(PathPatternParser.defaultInstance::parse).toList();
    private static final String USER_INFO_CACHE_KEY = "user-info";
    private static final String RESPONSE_ATTACHMENT_CACHE_KEY = "response-attachment";
    private final String name;
    private final String apiPrefix;
    private final String callbackPathPrefix;
    private final String publicUserverOrigin;
    private final boolean mainSite;
    private final UserverConfig config;
    private final UserverApiClient apiClient;
    private final UserverAdminApiClient adminApiClient;
    private final Cache userInfoCache;
    private final Cache responseAttachmentCache;
    private final ConcurrentMap<String, PathPattern> contentLogExclusions = new ConcurrentHashMap<>();

    private UserverSite(Builder builder, UserverApiClient apiClient) {
        super(builder.config, apiClient);
        this.name = builder.name;
        this.apiPrefix = builder.apiPrefix;
        this.callbackPathPrefix = builder.callbackPathPrefix;
        this.publicUserverOrigin = builder.publicUserverOrigin;
        this.mainSite = builder.mainSite;
        this.config = builder.config;
        this.apiClient = apiClient;
        this.adminApiClient = new UserverAdminApiClient(builder.config);
        this.userInfoCache = requireCache(
                builder.cacheManager,
                cacheName(name, USER_INFO_CACHE_KEY));
        this.responseAttachmentCache = requireCache(
                builder.cacheManager,
                cacheName(name, RESPONSE_ATTACHMENT_CACHE_KEY));
    }

    public static Builder builder(
            String name,
            UserverConfig config,
            CacheManager cacheManager) {
        return new Builder(name, config, cacheManager);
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

    public boolean mainSite() {
        return mainSite;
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

    public UserverSite addExcludeContentLogPath(String pathPattern) {
        String value = pathPattern == null ? null : pathPattern.trim();
        if (value == null || value.isEmpty() || !value.startsWith("/") || value.startsWith("//")
                || value.contains("?") || value.contains("#")) {
            throw new IllegalArgumentException("contentLogPathPattern is invalid");
        }
        contentLogExclusions.computeIfAbsent(value, PathPatternParser.defaultInstance::parse);
        return this;
    }

    boolean isContentLogPathExcluded(String path) {
        PathContainer requestPath = PathContainer.parsePath(path);
        return DEFAULT_CONTENT_LOG_EXCLUSIONS.stream().anyMatch(pattern -> pattern.matches(requestPath))
                || contentLogExclusions.values().stream().anyMatch(pattern -> pattern.matches(requestPath));
    }

    public String buildLoginLink(String fallbackOrigin, String redirect) {
        return buildPublicLink(fallbackOrigin, redirect, null);
    }

    public String buildAccountLink(String fallbackOrigin, String redirect) {
        return buildPublicLink(fallbackOrigin, redirect, "home");
    }

    @Override
    public Result<UserverUserInfo> getUserInfo(AccessAuth auth) {
        Objects.requireNonNull(auth, "auth is required");
        String accessId = requireAccessId(auth.getAccessId());
        UserverUserInfo cached = userInfoCache.get(accessId, UserverUserInfo.class);
        if (cached != null) {
            return Result.success(cached);
        }
        Result<UserverUserInfo> result = super.getUserInfo(auth);
        if (result.isSuccess()) {
            userInfoCache.put(accessId, result.getData());
        }
        return result;
    }

    public void invalidateUserInfo(String accessId) {
        userInfoCache.evict(requireAccessId(accessId));
    }

    public void addAtt(String accessId, ResponseAttachment attachment) {
        String key = requireAccessId(accessId);
        Objects.requireNonNull(attachment, "attachment is required");
        PendingResponseAttachments pending = responseAttachmentCache.get(
                key,
                PendingResponseAttachments.class);
        List<ResponseAttachment> attachments = new ArrayList<>();
        if (pending != null) {
            attachments.addAll(pending.attachments());
        }
        attachments.add(attachment);
        responseAttachmentCache.put(key, new PendingResponseAttachments(attachments));
    }

    List<ResponseAttachment> takeAtt(String accessId) {
        String key = requireAccessId(accessId);
        PendingResponseAttachments pending = responseAttachmentCache.get(
                key,
                PendingResponseAttachments.class);
        if (pending == null) {
            return List.of();
        }
        responseAttachmentCache.evict(key);
        return pending.attachments();
    }

    public static String userInfoCacheName(String siteName) {
        return cacheName(requireName(siteName), USER_INFO_CACHE_KEY);
    }

    public static String responseAttachmentCacheName(String siteName) {
        return cacheName(requireName(siteName), RESPONSE_ATTACHMENT_CACHE_KEY);
    }

    private String buildPublicLink(String fallbackOrigin, String redirect, String view) {
        String origin = publicUserverOrigin == null
                ? requireOrigin(fallbackOrigin)
                : publicUserverOrigin;
        URI returnUri = URI.create(Objects.requireNonNull(redirect, "redirect is required"));
        UriComponentsBuilder link = UriComponentsBuilder.fromUriString(origin)
                .replacePath(config.getLoginPath())
                .queryParam("id", config.getWebsiteCredential().getId())
                .queryParam("redirect", returnUri);
        if (view != null) {
            link.queryParam("view", view);
        }
        return link.build().encode().toUriString();
    }

    public static final class Builder {
        private final String name;
        private final UserverConfig config;
        private final CacheManager cacheManager;
        private String apiPrefix;
        private String callbackPathPrefix;
        private String publicUserverOrigin;
        private UserverApiClient apiClient;
        private boolean mainSite;

        private Builder(
                String name,
                UserverConfig config,
                CacheManager cacheManager) {
            this.name = requireName(name);
            this.config = Objects.requireNonNull(config, "config is required");
            this.cacheManager = Objects.requireNonNull(
                    cacheManager,
                    "cacheManager is required");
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

        Builder mainSite() {
            this.mainSite = true;
            return this;
        }

        Builder apiClient(UserverApiClient apiClient) {
            this.apiClient = Objects.requireNonNull(apiClient, "apiClient is required");
            return this;
        }

        public UserverSite build() {
            config.requireWebsiteCredential(name);
            if (apiClient == null) {
                apiClient = new UserverApiClient(config);
            }
            return new UserverSite(this, apiClient);
        }
    }

    private static String requireName(String value) {
        String name = value == null ? null : value.trim();
        if (name == null || name.isEmpty() || !name.matches("[a-z][a-z0-9-]*")) {
            throw new IllegalArgumentException("site name is invalid");
        }
        return name;
    }

    private static String requireAccessId(String value) {
        if (value == null) {
            throw new IllegalArgumentException("accessId is required");
        }
        String accessId = value.trim();
        if (accessId.isEmpty()) {
            throw new IllegalArgumentException("accessId is required");
        }
        return accessId;
    }

    private static String cacheName(String siteName, String key) {
        return siteName + ".userver." + key;
    }

    private static Cache requireCache(CacheManager cacheManager, String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache == null) {
            throw new IllegalStateException(
                    "Userver site cache is not configured: " + cacheName);
        }
        return cache;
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
