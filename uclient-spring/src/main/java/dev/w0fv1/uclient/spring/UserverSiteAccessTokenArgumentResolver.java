package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.value.UserverRequestHeaders;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.authorizer.AccessTokenUtils;
import dev.w0fv1.uclient.value.UserverTokenAudience;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.eunm.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UserverSiteAccessTokenArgumentResolver implements HandlerMethodArgumentResolver {
    static final String ACCESS_ATTRIBUTE =
            UserverSiteAccessTokenArgumentResolver.class.getName() + ".access";
    private final Map<String, UserverSite> sitesByName;
    private final BasicAuthenticator basicAuthenticator;
    private static final AccessTokenUtils tokenUtils = new AccessTokenUtils();
    private static final AccessAuthorizer authorizer = new AccessAuthorizer();

    public UserverSiteAccessTokenArgumentResolver(List<UserverSite> sites) {
        this(sites, Userver::loginByBasicAuthorization);
    }

    UserverSiteAccessTokenArgumentResolver(List<UserverSite> sites, BasicAuthenticator basicAuthenticator) {
        Map<String, UserverSite> bindings = new LinkedHashMap<>();
        for (UserverSite site : sites) {
            UserverSite previous = bindings.put(site.name(), site);
            if (previous != null) {
                throw new IllegalStateException("Duplicate userver site name: " + site.name());
            }
        }
        this.sitesByName = Map.copyOf(bindings);
        this.basicAuthenticator = basicAuthenticator;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AccessAuth.class.equals(parameter.getParameterType())
                && parameter.hasParameterAnnotation(UserverWebsiteUserAccessControl.class);
    }

    @Override
    public AccessAuth resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        UserverWebsiteUserAccessControl access = parameter.getParameterAnnotation(UserverWebsiteUserAccessControl.class);
        UserverSite site = access == null ? null : sitesByName.get(access.site());
        if (site == null) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }

        String token = webRequest.getHeader(UserverRequestHeaders.ACCESS_AUTHORIZATION);
        String basicAuthorization = webRequest.getHeader("Authorization");
        if (token != null && token.isBlank() || basicAuthorization != null && basicAuthorization.isBlank()) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }
        if (token != null && !token.isBlank() && basicAuthorization != null && !basicAuthorization.isBlank()) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }
        if ((token == null || token.isBlank()) && basicAuthorization != null && !basicAuthorization.isBlank()) {
            Result<UserverLoginData> login = basicAuthenticator.login(site, basicAuthorization);
            if (login.isFailed() || login.getData() == null || login.getData().getAccessToken() == null
                    || login.getData().getAccessToken().isBlank()) {
                throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
            }
            token = login.getData().getAccessToken();
        }
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String audience = UserverTokenAudience.website(site.config().getWebsiteCredential().getUuid());
        boolean useSession = token == null && basicAuthorization == null;
        if (useSession) {
            token = UserverHttpSession.accessToken(request, audience);
        }
        String deviceId = UserverAccessTokenArgumentResolver.resolveDeviceId(
                request, webRequest.getNativeResponse(HttpServletResponse.class));
        AccessAuth auth;
        try {
            auth = authenticate(site, token, deviceId, access.role());
        } catch (AccessControlException exception) {
            if (!useSession || access.role() != Role.ANONYMOUS || exception.getResult() != AccessAuthorizer.AuthResult.EXPIRED) {
                throw exception;
            }
            UserverHttpSession.clear(request, audience);
            token = null;
            auth = authenticate(site, null, deviceId, Role.ANONYMOUS);
        }
        webRequest.setAttribute(ACCESS_ATTRIBUTE, new ResolvedAccess(site, auth, token), NativeWebRequest.SCOPE_REQUEST);
        return auth;
    }

    public static void persistSession(HttpServletRequest request) {
        if (!(request.getAttribute(ACCESS_ATTRIBUTE) instanceof ResolvedAccess access)
                || !access.auth().isAuthenticatedUser() || access.token() == null) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }
        String audience = UserverTokenAudience.website(access.site().config().getWebsiteCredential().getUuid());
        UserverHttpSession.save(request, audience, new UserverHttpSession.Tokens(null, access.token()));
    }

    record ResolvedAccess(UserverSite site, AccessAuth auth, String token) {}

    static AccessAuth authenticate(UserverSite site, String token, String deviceId,
                                   Role role) {
        AccessAuth auth = AccessAuth.AnonymousAccessAuth();
        if (token != null && !token.isBlank()) {
            auth = tokenUtils.decodeAuthorizationHeader(
                    token,
                    UserverTokenAudience.website(site.config().getWebsiteCredential().getUuid()),
                    site.config().getUserTokenSecret());
        }
        auth.setDeviceId(deviceId);

        AccessAuthorizer.AuthResult result = authorizer.authorize(
                auth,
                role);
        if (result != AccessAuthorizer.AuthResult.PASS) {
            throw new AccessControlException(result);
        }
        return auth;
    }

    @FunctionalInterface
    interface BasicAuthenticator {
        Result<UserverLoginData> login(UserverSite site, String authorization);
    }
}
