package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.value.UserverRequestHeaders;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.authorizer.AccessTokenUtils;
import dev.w0fv1.uclient.value.UserverTokenAudience;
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
    static final String AUTH_ATTRIBUTE =
            UserverSiteAccessTokenArgumentResolver.class.getName() + ".auth";
    static final String SITE_ATTRIBUTE =
            UserverSiteAccessTokenArgumentResolver.class.getName() + ".site";
    private final Map<String, UserverSite> sitesByName;
    private static final AccessTokenUtils tokenUtils = new AccessTokenUtils();
    private static final AccessAuthorizer authorizer = new AccessAuthorizer();

    public UserverSiteAccessTokenArgumentResolver(List<UserverSite> sites) {
        Map<String, UserverSite> bindings = new LinkedHashMap<>();
        for (UserverSite site : sites) {
            UserverSite previous = bindings.put(site.name(), site);
            if (previous != null) {
                throw new IllegalStateException("Duplicate userver site name: " + site.name());
            }
        }
        this.sitesByName = Map.copyOf(bindings);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AccessAuth.class.equals(parameter.getParameterType())
                && parameter.hasParameterAnnotation(UserverAccess.class);
    }

    @Override
    public AccessAuth resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        UserverAccess access = parameter.getParameterAnnotation(UserverAccess.class);
        UserverSite site = access == null ? null : sitesByName.get(access.site());
        if (site == null) {
            throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
        }

        String token = webRequest.getHeader(UserverRequestHeaders.ACCESS_AUTHORIZATION);
        String deviceId = UserverAccessTokenArgumentResolver.resolveDeviceId(
                webRequest.getNativeRequest(HttpServletRequest.class), webRequest.getNativeResponse(HttpServletResponse.class));
        AccessAuth auth = authenticate(site, token, deviceId, access.role());
        webRequest.setAttribute(AUTH_ATTRIBUTE, auth, NativeWebRequest.SCOPE_REQUEST);
        webRequest.setAttribute(SITE_ATTRIBUTE, site, NativeWebRequest.SCOPE_REQUEST);
        return auth;
    }

    static AccessAuth authenticate(UserverSite site, String token, String deviceId,
                                   dev.w0fv1.uclient.value.eunm.Role role) {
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
}
