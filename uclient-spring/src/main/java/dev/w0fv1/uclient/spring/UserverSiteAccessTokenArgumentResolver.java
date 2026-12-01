package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.UserverRequestHeader;
import dev.w0fv1.uclient.value.UserverTokenAudience;
import dev.w0fv1.uclient.value.eunm.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public final class UserverSiteAccessTokenArgumentResolver implements HandlerMethodArgumentResolver {
    static final String ACCESS_ATTRIBUTE =
            UserverSiteAccessTokenArgumentResolver.class.getName() + ".access";
    private final Map<String, Userver> sitesByName;
    private final BasicAuthenticator basicAuthenticator;

    public UserverSiteAccessTokenArgumentResolver(List<Userver> sites) {
        this(sites, Userver::loginByBasicAuthorization);
    }

    UserverSiteAccessTokenArgumentResolver(List<Userver> sites, BasicAuthenticator basicAuthenticator) {
        Map<String, Userver> bindings = new LinkedHashMap<>();
        for (Userver site : sites) {
            Userver previous = bindings.put(site.web().name(), site);
            if (previous != null) {
                throw new IllegalStateException("Duplicate userver site name: " + site.web().name());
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
        Userver site = access == null ? null : sitesByName.get(access.site());
        if (site == null) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }

        String token = webRequest.getHeader(UserverRequestHeader.ACCESS_AUTHORIZATION);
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
        UserverHttpSession.save(request, audience, new UserverHttpSession.TokenPair(null, access.token()));
    }

    record ResolvedAccess(Userver site, AccessAuth auth, String token) {}

    static AccessAuth authenticate(Userver site, String token, String deviceId,
                                   Role role) {
        return Userver.authenticate(site.config(), token, deviceId, role);
    }

    @FunctionalInterface
    interface BasicAuthenticator {
        Result<UserverLoginData> login(Userver site, String authorization);
    }
}
