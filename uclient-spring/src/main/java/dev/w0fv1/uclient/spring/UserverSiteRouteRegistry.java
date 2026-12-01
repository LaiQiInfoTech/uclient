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
import java.util.function.Supplier;
import dev.w0fv1.uclient.authorizer.AccessAuth;

public final class UserverSiteRouteRegistry {
    private UserverSiteRouteRegistry() {
    }

    public static RouterFunction<ServerResponse> create(
            List<Userver> sites,
            List<UserverCallbackContributor> contributors) {
        validateSites(sites);
        Map<String, UserverSiteCallbackRegistry> callbacks = callbacksBySite(sites, contributors);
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
            routes.POST(callback + "/payment", request -> payment(request, site, siteCallbacks));
            routes.POST(callback + "/refund", request -> refund(request, site, siteCallbacks));
            routes.POST(callback + "/user-update", request -> userUpdate(request, site, siteCallbacks));
            routes.POST(callback + "/thread", request -> thread(request, site, siteCallbacks));
            routes.POST(callback + "/mail", request -> mail(request, site, siteCallbacks));
            routes.POST(callback + "/wallet-transfer", request -> walletTransfer(request, site, siteCallbacks));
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

    private static ServerResponse refund(ServerRequest request, Userver site, UserverSiteCallbackRegistry callbacks) {
        ServerResponse failure = authenticate(request, site);
        if (failure != null) return failure;
        dev.w0fv1.uclient.value.UserverRefund notify = body(request, dev.w0fv1.uclient.value.UserverRefund.class);
        if (notify == null || notify.requestId() == null || notify.amount() == null || notify.amount().signum() <= 0 || notify.status() == null) {
            return ServerResponse.badRequest().body("fail: refund notify is invalid");
        }
        return execute(() -> callbacks.handleRefund(notify));
    }

    private static ServerResponse payment(
            ServerRequest request,
            Userver site,
            UserverSiteCallbackRegistry callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        if (!callbacks.supportsPayment()) {
            return unsupported(site, "payment");
        }
        UserverPaymentNotify notify = body(request, UserverPaymentNotify.class);
        if (notify == null || notify.getOrderId() == null || notify.getOrderId().isBlank()) {
            return ServerResponse.badRequest().body("fail: payment notify is invalid");
        }
        return execute(() -> callbacks.handlePayment(notify));
    }

    private static ServerResponse userUpdate(
            ServerRequest request,
            Userver site,
            UserverSiteCallbackRegistry callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        UserverUserUpdate notify = body(request, UserverUserUpdate.class);
        if (notify == null || notify.user() == null || notify.user().getAccessId() == null
                || notify.user().getAccessId().isBlank()) {
            return ServerResponse.badRequest().body("fail: user update notify is invalid");
        }
        site.web().invalidateUserInfo(notify.user().getAccessId());
        return execute(() -> callbacks.handleUserUpdate(notify));
    }

    private static ServerResponse thread(
            ServerRequest request,
            Userver site,
            UserverSiteCallbackRegistry callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        if (!callbacks.supportsThread()) {
            return unsupported(site, "thread");
        }
        UserverThreadNotify notify = body(request, UserverThreadNotify.class);
        if (notify == null || notify.getThreadUuid() == null || notify.getThreadUuid().isBlank()) {
            return ServerResponse.badRequest().body("fail: thread notify is invalid");
        }
        return execute(() -> callbacks.handleThread(notify));
    }

    private static ServerResponse mail(
            ServerRequest request,
            Userver site,
            UserverSiteCallbackRegistry callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        if (!callbacks.supportsMail()) {
            return unsupported(site, "mail");
        }
        UserverMailNotify notify = body(request, UserverMailNotify.class);
        if (notify == null || notify.getMailId() == null) {
            return ServerResponse.badRequest().body("fail: mail notify is invalid");
        }
        return execute(() -> callbacks.handleMail(notify));
    }

    private static ServerResponse walletTransfer(
            ServerRequest request,
            Userver site,
            UserverSiteCallbackRegistry callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        if (!callbacks.supportsWalletTransfer()) {
            return unsupported(site, "wallet-transfer");
        }
        UserverWalletTransferRequest notify = body(request, UserverWalletTransferRequest.class);
        if (notify == null || notify.getUuid() == null || notify.getUuid().isBlank()) {
            return ServerResponse.badRequest().body("fail: wallet transfer notify is invalid");
        }
        return execute(() -> callbacks.handleWalletTransfer(notify));
    }

    private static ServerResponse authenticate(ServerRequest request, Userver site) {
        Result<Void> result = site.authenticateCallback(
                request.headers().firstHeader("Website-Uuid"),
                request.headers().firstHeader("Website-Secret"));
        if (result.isFailed()) {
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("fail: unauthorized");
        }
        return null;
    }

    private static ServerResponse execute(Supplier<Result<Void>> operation) {
        Result<Void> result = operation.get();
        if (result.isFailed()) {
            return ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("fail: " + result.getMessage());
        }
        return ServerResponse.ok().body("success");
    }

    private static ServerResponse unsupported(Userver site, String event) {
        return ServerResponse.status(HttpStatus.NOT_IMPLEMENTED)
                .body("fail: " + event + " callback is unsupported for " + site.web().name());
    }

    private static <T> T body(ServerRequest request, Class<T> type) {
        try {
            return request.body(type);
        } catch (Exception exception) {
            LoggerFactory.getLogger(UserverSiteRouteRegistry.class).warn("读取 Userver 回调请求失败 path={}", request.path(), exception);
            return null;
        }
    }

    private static Map<String, UserverSiteCallbackRegistry> callbacksBySite(
            List<Userver> sites,
            List<UserverCallbackContributor> contributors) {
        Map<String, UserverSiteCallbackRegistry> callbacks = new LinkedHashMap<>();
        for (Userver site : sites) {
            callbacks.put(site.web().name(), new UserverSiteCallbackRegistry());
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
        }
    }
}
