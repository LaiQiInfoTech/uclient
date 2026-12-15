package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import org.slf4j.LoggerFactory;
import dev.w0fv1.uclient.dto.TrackBehavior;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverMailNotify;
import dev.w0fv1.uclient.value.UserverPaymentNotify;
import dev.w0fv1.uclient.value.UserverThreadNotify;
import dev.w0fv1.uclient.value.UserverUserUpdate;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import dev.w0fv1.uclient.authorizer.AccessAuth;

public final class UserverSiteRouteRegistry {
    private UserverSiteRouteRegistry() {
    }

    public static RouterFunction<ServerResponse> create(
            List<Userver> sites,
            List<UserverCallbackContributor> contributors) {
        return createRoutes(sites, callbacksBySite(sites, contributors));
    }

    static RouterFunction<ServerResponse> createRoutes(List<Userver> sites, Map<String, UserverSiteCallbackRegistry> callbacks) {
        if (sites.isEmpty()) {
            return request -> java.util.Optional.empty();
        }
        RouterFunctions.Builder routes = RouterFunctions.route();
        for (Userver site : sites) {
            UserverSiteCallbackRegistry siteCallbacks = callbacks.get(site.web().name());
            String api = site.web().apiPrefix();
            String callback = site.web().callbackPathPrefix();
            routes.GET(api + "/auth-bootstrap", request -> authBootstrap(site));
            routes.POST(api + "/track", request -> track(request, site));
            routes.PUT(api + "/notification/device", request -> notificationDevice(request, site));
            routes.DELETE(api + "/notification/device", request -> notificationDevice(request, site));
            routes.GET(callback + "/payment", UserverSiteRouteRegistry::ping);
            routes.GET(callback + "/user-update", UserverSiteRouteRegistry::ping);
            routes.GET(callback + "/thread", UserverSiteRouteRegistry::ping);
            routes.GET(callback + "/mail", UserverSiteRouteRegistry::ping);
            routes.GET(callback + "/wallet-transfer", UserverSiteRouteRegistry::ping);
            routes.POST(callback + "/{event}", request -> receive(request, site, siteCallbacks, request.pathVariable("event")));
        }
        return routes.build();
    }

    private static ServerResponse authBootstrap(Userver site) {
        String origin = site.web().publicUserverOrigin();
        if (origin == null) {
            origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        }
        Long websiteId = site.config().getWebsiteCredential().getId();
        return ServerResponse.ok().body(IResponse.success(
                new UserverAuthBootstrap(websiteId, origin, site.web().apiPrefix() + "/track", site.web().apiPrefix() + "/notification/device")));
    }

    private static ServerResponse notificationDevice(ServerRequest request, Userver site) {
        try {
            AccessAuth auth = UserverSiteAccessTokenArgumentResolver.authenticate(site,
                    request.headers().firstHeader(dev.w0fv1.uclient.value.UserverRequestHeader.ACCESS_AUTHORIZATION),
                    request.headers().firstHeader(dev.w0fv1.uclient.value.UserverRequestHeader.DEVICE_ID),
                    dev.w0fv1.uclient.value.eunm.Role.USER);
            if (request.method() == org.springframework.http.HttpMethod.DELETE) {
                String application = request.param("application").orElse("");
                String installation = request.param("installation").orElse("");
                if (application.isBlank() || application.length() > 64 || installation.isBlank() || installation.length() > 64) {
                    return ServerResponse.badRequest().body(IResponse.fail("bad_request", "设备标识无效"));
                }
                return ServerResponse.ok().body(IResponse.fromResult(site.disableNotificationDevice(auth.getAccessId(), application, installation)));
            }
            dev.w0fv1.uclient.dto.RegisterNotificationDevice device = body(request, dev.w0fv1.uclient.dto.RegisterNotificationDevice.class);
            if (device == null) {
                return ServerResponse.badRequest().body(IResponse.fail("bad_request", "设备信息无效"));
            }
            return ServerResponse.ok().body(IResponse.fromResult(site.bindNotificationDevice(auth.getAccessId(), device)));
        } catch (dev.w0fv1.uclient.authorizer.AccessControlException failure) {
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body(IResponse.fail(failure.getCode(), failure.getMessage()));
        }
    }

    private static ServerResponse track(ServerRequest request, Userver site) {
        TrackBehavior behavior = body(request, TrackBehavior.class);
        if (behavior == null) {
            return ServerResponse.badRequest()
                    .body(IResponse.fail("bad_request", "行为数据无效"));
        }
        Result<Void> result = site.track(behavior.key());
        return ServerResponse.ok().body(IResponse.fromResult(result));
    }

    private static ServerResponse ping(ServerRequest request) {
        return ServerResponse.ok().body("success");
    }

    private static ServerResponse receive(ServerRequest request, Userver site,
                                          UserverSiteCallbackRegistry callbacks, String event) {
        ServerResponse failure = authenticate(request, site);
        if (failure != null) {
            return failure;
        }
        JsonNode data = body(request, JsonNode.class);
        if (data == null) {
            return ServerResponse.badRequest().body("fail: invalid payload");
        }
        DeliveryResult result = dispatch(site, callbacks, event, data);
        return ServerResponse.status(result.status()).body(result.body());
    }

    static DeliveryResult dispatch(Userver site, UserverSiteCallbackRegistry callbacks, String event, JsonNode data) {
        Result<Void> result;
        JsonMapper json = JsonMapper.shared();
        try {
            switch (event) {
                case "payment" -> {
                    if (!callbacks.supportsPayment()) return unsupported(site, event);
                    UserverPaymentNotify notify = json.treeToValue(data, UserverPaymentNotify.class);
                    if (notify == null || notify.getOrderId() == null || notify.getOrderId().isBlank()) return invalid();
                    result = callbacks.handlePayment(notify);
                }
                case "refund" -> {
                    dev.w0fv1.uclient.value.UserverRefund notify = json.treeToValue(data, dev.w0fv1.uclient.value.UserverRefund.class);
                    if (notify == null || notify.requestId() == null || notify.amount() == null
                            || notify.amount().signum() <= 0 || notify.status() == null) return invalid();
                    result = callbacks.handleRefund(notify);
                }
                case "user-update" -> {
                    UserverUserUpdate notify = json.treeToValue(data, UserverUserUpdate.class);
                    if (notify == null || notify.user() == null || notify.user().getAccessId() == null
                            || notify.user().getAccessId().isBlank()) return invalid();
                    site.web().invalidateUserInfo(notify.user().getAccessId());
                    result = callbacks.handleUserUpdate(notify);
                }
                case "thread" -> {
                    if (!callbacks.supportsThread()) return unsupported(site, event);
                    UserverThreadNotify notify = json.treeToValue(data, UserverThreadNotify.class);
                    if (notify == null || notify.getThreadUuid() == null || notify.getThreadUuid().isBlank()) return invalid();
                    result = callbacks.handleThread(notify);
                }
                case "mail" -> {
                    if (!callbacks.supportsMail()) return unsupported(site, event);
                    UserverMailNotify notify = json.treeToValue(data, UserverMailNotify.class);
                    if (notify == null || notify.getMailId() == null) return invalid();
                    result = callbacks.handleMail(notify);
                }
                case "wallet-transfer" -> {
                    if (!callbacks.supportsWalletTransfer()) return unsupported(site, event);
                    UserverWalletTransferRequest notify = json.treeToValue(data, UserverWalletTransferRequest.class);
                    if (notify == null || notify.getUuid() == null || notify.getUuid().isBlank()) return invalid();
                    result = callbacks.handleWalletTransfer(notify);
                }
                default -> {
                    if (!callbacks.supportsEvent(event)) return unsupported(site, event);
                    result = callbacks.handleEvent(event, data);
                }
            }
        } catch (tools.jackson.core.JacksonException failure) {
            return invalid();
        }
        if (result.isFailed()) {
            return new DeliveryResult(HttpStatus.INTERNAL_SERVER_ERROR, "fail: " + result.getMessage());
        }
        return new DeliveryResult(HttpStatus.OK, "success");
    }

    private static DeliveryResult invalid() {
        return new DeliveryResult(HttpStatus.BAD_REQUEST, "fail: invalid payload");
    }

    private static DeliveryResult unsupported(Userver site, String event) {
        return new DeliveryResult(HttpStatus.NOT_IMPLEMENTED, "fail: " + event + " callback is unsupported for " + site.web().name());
    }

    record DeliveryResult(HttpStatus status, String body) {}

    private static ServerResponse authenticate(ServerRequest request, Userver site) {
        Result<Void> result = site.authenticateCallback(
                request.headers().firstHeader("Website-Uuid"),
                request.headers().firstHeader("Website-Secret"));
        if (result.isFailed()) {
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("fail: unauthorized");
        }
        return null;
    }

    private static <T> T body(ServerRequest request, Class<T> type) {
        try {
            return request.body(type);
        } catch (Exception exception) {
            LoggerFactory.getLogger(UserverSiteRouteRegistry.class).warn("读取 Userver 回调请求失败 path={}", request.path(), exception);
            return null;
        }
    }

    static Map<String, UserverSiteCallbackRegistry> callbacksBySite(
            List<Userver> sites,
            List<UserverCallbackContributor> contributors) {
        validateSites(sites);
        Map<String, UserverSiteCallbackRegistry> callbacks = new LinkedHashMap<>();
        for (Userver site : sites) {
            UserverSiteCallbackRegistry registry = new UserverSiteCallbackRegistry();
            registry.event("moderation-completed", dev.w0fv1.uclient.value.moderation.ModerationCompleted.class,
                    site.moderation()::deliver);
            callbacks.put(site.web().name(), registry);
        }
        for (UserverCallbackContributor contributor : contributors) {
            UserverSiteCallbackRegistry siteCallbacks = callbacks.get(contributor.siteName());
            if (siteCallbacks == null) {
                throw new IllegalStateException(
                        "Userver callback contributor references unknown site: " + contributor.siteName());
            }
            contributor.contribution().accept(siteCallbacks);
        }
        return Map.copyOf(callbacks);
    }

    private static void validateSites(List<Userver> sites) {
        Set<String> names = new LinkedHashSet<>();
        Set<String> apiPrefixes = new LinkedHashSet<>();
        Set<String> callbackPrefixes = new LinkedHashSet<>();
        Set<SiteIdentity> identities = new LinkedHashSet<>();
        for (Userver site : sites) {
            if (!names.add(site.web().name())) {
                throw new IllegalStateException("Duplicate userver site name: " + site.web().name());
            }
            if (!apiPrefixes.add(site.web().apiPrefix())) {
                throw new IllegalStateException("Duplicate userver site apiPrefix: " + site.web().apiPrefix());
            }
            if (!callbackPrefixes.add(site.web().callbackPathPrefix())) {
                throw new IllegalStateException(
                        "Duplicate userver site callbackPathPrefix: " + site.web().callbackPathPrefix());
            }
            dev.w0fv1.uclient.value.UserverWebsiteCredential credential = site.config().getWebsiteCredential();
            if (credential != null && credential.isValid() &&
                    !identities.add(new SiteIdentity(site.config().getHost(), credential.getId()))) {
                throw new IllegalStateException("Duplicate userver site identity: " + credential.getId());
            }
        }
    }
    private record SiteIdentity(String host, Long id) {}
}
