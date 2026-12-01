package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.UserverWeb;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.value.ResponseAttachment;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverUserInfo;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

public final class SpringWebsiteBuilder {
    public static final String USER_INFO_CACHE = "userver.user-info";
    public static final String RESPONSE_ATTACHMENT_CACHE = "userver.response-attachment";

    private static final class Client extends Userver implements UserverWeb {
        @Override
        public UserverWeb web() {
            return this;
        }

        private final String name;
        private final String apiPrefix;
        private final String callbackPathPrefix;
        private final String publicUserverOrigin;
        private final UserverConfig config;
        private final Cache userInfoCache;
        private final Cache responseAttachmentCache;
        private final ConcurrentMap<String, PathPattern> contentLogExclusions = new ConcurrentHashMap<>();

        private Client(SpringWebsiteBuilder builder, UserverApiClient apiClient) {
            super(builder.config, apiClient);
            this.name = builder.name;
            this.apiPrefix = builder.apiPrefix;
            this.callbackPathPrefix = builder.callbackPathPrefix;
            this.publicUserverOrigin = builder.publicUserverOrigin;
            this.config = builder.config;
            this.userInfoCache = requireCache(
                    builder.cacheManager,
                    USER_INFO_CACHE);
            this.responseAttachmentCache = requireCache(
                    builder.cacheManager,
                    RESPONSE_ATTACHMENT_CACHE);
        }

        private String cacheKey(String accessId) {
            return name + ":" + config.getWebsiteCredential().getUuid() + ":" + requireAccessId(accessId);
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



        public UserverWeb addExcludeContentLogPath(String pathPattern) {
            String value = pathPattern == null ? null : pathPattern.trim();
            if (value == null || value.isEmpty() || !value.startsWith("/") || value.startsWith("//")
                    || value.contains("?") || value.contains("#")) {
                throw new IllegalArgumentException("contentLogPathPattern is invalid");
            }
            contentLogExclusions.computeIfAbsent(value, PathPatternParser.defaultInstance::parse);
            return this;
        }

        public boolean isContentLogPathExcluded(String path) {
            PathContainer requestPath = PathContainer.parsePath(path);
            return contentLogExclusions.values().stream().anyMatch(pattern -> pattern.matches(requestPath));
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
            String accessId = cacheKey(auth.getAccessId());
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
            userInfoCache.evict(cacheKey(accessId));
        }

        public void addAtt(String accessId, ResponseAttachment attachment) {
            String key = cacheKey(accessId);
            Objects.requireNonNull(attachment, "attachment is required");
            PendingResponseAttachmentBatch pending = responseAttachmentCache.get(
                    key,
                    PendingResponseAttachmentBatch.class);
            List<ResponseAttachment> attachments = new ArrayList<>();
            if (pending != null) {
                attachments.addAll(pending.attachments());
            }
            attachments.add(attachment);
            responseAttachmentCache.put(key, new PendingResponseAttachmentBatch(attachments));
        }

        public List<ResponseAttachment> takeAtt(String accessId) {
            String key = cacheKey(accessId);
            PendingResponseAttachmentBatch pending = responseAttachmentCache.get(
                    key,
                    PendingResponseAttachmentBatch.class);
            if (pending == null) {
                return List.of();
            }
            responseAttachmentCache.evict(key);
            return pending.attachments();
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

    }

    private final String name;
    private final UserverConfig config;
    private final CacheManager cacheManager;
    private String apiPrefix;
    private String callbackPathPrefix;
    private String publicUserverOrigin;
    private UserverApiClient apiClient;

    public SpringWebsiteBuilder(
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

    public SpringWebsiteBuilder apiPrefix(String apiPrefix) {
        this.apiPrefix = requirePathPrefix(apiPrefix, "apiPrefix");
        return this;
    }

    public SpringWebsiteBuilder callbackPathPrefix(String callbackPathPrefix) {
        this.callbackPathPrefix = requirePathPrefix(callbackPathPrefix, "callbackPathPrefix");
        return this;
    }

    public SpringWebsiteBuilder publicUserverOrigin(String publicUserverOrigin) {
        this.publicUserverOrigin = requireOrigin(publicUserverOrigin);
        return this;
    }

    SpringWebsiteBuilder apiClient(UserverApiClient apiClient) {
        this.apiClient = Objects.requireNonNull(apiClient, "apiClient is required");
        return this;
    }

    public Userver build() {
        config.requireWebsiteCredential(name);
        if (apiClient == null) {
            apiClient = new UserverApiClient(config);
        }
        return new Client(this, apiClient);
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
