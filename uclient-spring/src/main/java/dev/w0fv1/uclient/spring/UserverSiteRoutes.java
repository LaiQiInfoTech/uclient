package dev.w0fv1.uclient.spring;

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

public final class UserverSiteRoutes {
    private UserverSiteRoutes() {
    }

    public static RouterFunction<ServerResponse> create(
            List<UserverSite> sites,
            List<UserverCallbackContributor> contributors) {
        validateSites(sites);
        Map<String, UserverSiteCallbacks> callbacks = callbacksBySite(sites, contributors);
        RouterFunctions.Builder routes = RouterFunctions.route();
        for (UserverSite site : sites) {
            UserverSiteCallbacks siteCallbacks = callbacks.get(site.name());
            String api = site.apiPrefix();
            String callback = site.callbackPathPrefix();
            routes.GET(api + "/auth-bootstrap", request -> authBootstrap(site));
            routes.POST(api + "/track", request -> track(request, site));
            routes.GET(callback + "/payment", UserverSiteRoutes::ping);
            routes.GET(callback + "/user-update", UserverSiteRoutes::ping);
            routes.GET(callback + "/thread", UserverSiteRoutes::ping);
            routes.GET(callback + "/mail", UserverSiteRoutes::ping);
            routes.GET(callback + "/wallet-transfer", UserverSiteRoutes::ping);
            routes.POST(callback + "/payment", request -> payment(request, site, siteCallbacks));
            routes.POST(callback + "/user-update", request -> userUpdate(request, site, siteCallbacks));
            routes.POST(callback + "/thread", request -> thread(request, site, siteCallbacks));
            routes.POST(callback + "/mail", request -> mail(request, site, siteCallbacks));
            routes.POST(callback + "/wallet-transfer", request -> walletTransfer(request, site, siteCallbacks));
        }
        return routes.build();
    }

    private static ServerResponse authBootstrap(UserverSite site) {
        String origin = site.publicUserverOrigin();
        if (origin == null) {
            origin = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        }
        Long websiteId = site.config().getWebsiteCredential().getId();
        return ServerResponse.ok().body(IResponse.success(
                new UserverAuthBootstrap(websiteId, origin, site.apiPrefix() + "/track")));
    }

    private static ServerResponse track(ServerRequest request, UserverSite site) {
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

    private static ServerResponse payment(
            ServerRequest request,
            UserverSite site,
            UserverSiteCallbacks callbacks) {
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
            UserverSite site,
            UserverSiteCallbacks callbacks) {
        ServerResponse authenticationFailure = authenticate(request, site);
        if (authenticationFailure != null) {
            return authenticationFailure;
        }
        UserverUserUpdate notify = body(request, UserverUserUpdate.class);
        if (notify == null || notify.user() == null || notify.user().getAccessId() == null
                || notify.user().getAccessId().isBlank()) {
            return ServerResponse.badRequest().body("fail: user update notify is invalid");
        }
        site.invalidateUserInfo(notify.user().getAccessId());
        return execute(() -> callbacks.handleUserUpdate(notify));
    }

    private static ServerResponse thread(
            ServerRequest request,
            UserverSite site,
            UserverSiteCallbacks callbacks) {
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
            UserverSite site,
            UserverSiteCallbacks callbacks) {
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
            UserverSite site,
            UserverSiteCallbacks callbacks) {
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

    private static ServerResponse authenticate(ServerRequest request, UserverSite site) {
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

    private static ServerResponse unsupported(UserverSite site, String event) {
        return ServerResponse.status(HttpStatus.NOT_IMPLEMENTED)
                .body("fail: " + event + " callback is unsupported for " + site.name());
    }

    private static <T> T body(ServerRequest request, Class<T> type) {
        try {
            return request.body(type);
        } catch (Exception exception) {
            return null;
        }
    }

    private static Map<String, UserverSiteCallbacks> callbacksBySite(
            List<UserverSite> sites,
            List<UserverCallbackContributor> contributors) {
        Map<String, UserverSiteCallbacks> callbacks = new LinkedHashMap<>();
        for (UserverSite site : sites) {
            callbacks.put(site.name(), new UserverSiteCallbacks());
        }
        for (UserverCallbackContributor contributor : contributors) {
            UserverSiteCallbacks siteCallbacks = callbacks.get(contributor.siteName());
            if (siteCallbacks == null) {
                throw new IllegalStateException(
                        "Userver callback contributor references unknown site: " + contributor.siteName());
            }
            contributor.contribution().accept(siteCallbacks);
        }
        return Map.copyOf(callbacks);
    }

    private static void validateSites(List<UserverSite> sites) {
        Set<String> names = new LinkedHashSet<>();
        Set<String> apiPrefixes = new LinkedHashSet<>();
        Set<String> callbackPrefixes = new LinkedHashSet<>();
        for (UserverSite site : sites) {
            if (!names.add(site.name())) {
                throw new IllegalStateException("Duplicate userver site name: " + site.name());
            }
            if (!apiPrefixes.add(site.apiPrefix())) {
                throw new IllegalStateException("Duplicate userver site apiPrefix: " + site.apiPrefix());
            }
            if (!callbackPrefixes.add(site.callbackPathPrefix())) {
                throw new IllegalStateException(
                        "Duplicate userver site callbackPathPrefix: " + site.callbackPathPrefix());
            }
        }
    }
}
