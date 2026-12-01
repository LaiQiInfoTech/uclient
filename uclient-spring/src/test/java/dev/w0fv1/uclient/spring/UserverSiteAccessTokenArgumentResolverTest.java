package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer.AuthResult;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.UserverTokenAudience;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;
import tools.jackson.databind.json.JsonMapper;

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverSiteAccessTokenArgumentResolverTest {
    private final Userver regenSite = site("regen", "regen-secret");
    private final UserverSiteAccessTokenArgumentResolver resolver =
            new UserverSiteAccessTokenArgumentResolver(List.of(site("nfirco", "nfirco-secret"), regenSite),
                    (site, authorization) -> Result.success(JsonMapper.shared().readValue("""
                            {"token":"userver-login-token","expiration":3600,"accessToken":"%s"}
                            """.formatted(token("regen-secret", "regen-uuid", Role.USER)), UserverLoginData.class)));

    @Test
    void rejectsBasicLoginResponseThatOnlyContainsTheUserverLoginToken() throws Exception {
        UserverSiteAccessTokenArgumentResolver resolver = new UserverSiteAccessTokenArgumentResolver(List.of(regenSite),
                (site, authorization) -> Result.success(new UserverLoginData(
                        null, token("regen-secret", "regen-uuid", Role.USER), 3600L)));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("regenUser"), null, new ServletWebRequest(request), null))
                .isInstanceOf(AccessControlException.class);
    }

    @Test
    void resolvesTokenWithTheExplicitSiteSecret() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Access-Authorization", token("regen-secret", "regen-uuid", Role.USER));

        AccessAuth auth = resolver.resolveArgument(
                parameter("regenUser"),
                null,
                new ServletWebRequest(request),
                null);

        assertThat(auth.getAccessId()).isEqualTo("user-1");
        assertThat(auth.hasRole(Role.USER)).isTrue();
        assertThat(auth.getExpiresAt()).isNotNull();
    }

    @Test
    void resolvesAdminTokenForUserAccess() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Access-Authorization", token("regen-secret", "regen-uuid", Role.ADMIN));

        AccessAuth auth = resolver.resolveArgument(
                parameter("regenUser"),
                null,
                new ServletWebRequest(request),
                null);

        assertThat(auth.hasRole(Role.ADMIN)).isTrue();
        assertThat(auth.hasRole(Role.USER)).isFalse();
    }

    @Test
    void resolvesSiteAdminFromTheVerifiedHttpSession() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/apim/action");
        request.addHeader("Origin", "http://localhost");
        UserverHttpSession.save(request, UserverTokenAudience.website("regen-uuid"),
                new UserverHttpSession.TokenPair(null, token("regen-secret", "regen-uuid", Role.ADMIN)));

        AccessAuth auth = resolver.resolveArgument(
                parameter("regenAdmin"), null, new ServletWebRequest(request), null);

        assertThat(auth.getAccessId()).isEqualTo("user-1");
        assertThat(auth.hasRole(Role.ADMIN)).isTrue();
    }

    @Test
    void rejectsOtherSiteSessionsAndCrossOriginSessionWrites() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/apim/action");
        request.addHeader("Origin", "https://other.example");
        UserverHttpSession.save(request, UserverTokenAudience.website("nfirco-uuid"),
                new UserverHttpSession.TokenPair(null, token("nfirco-secret", "nfirco-uuid", Role.ADMIN)));

        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("regenAdmin"), null, new ServletWebRequest(request), null))
                .isInstanceOf(AccessControlException.class);

        UserverHttpSession.save(request, UserverTokenAudience.website("regen-uuid"),
                new UserverHttpSession.TokenPair(null, token("regen-secret", "regen-uuid", Role.ADMIN)));
        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("regenAdmin"), null, new ServletWebRequest(request), null))
                .isInstanceOf(AccessControlException.class);
    }

    @Test
    void persistsOnlyTheVerifiedTokenFromBasicAndClearsItsAudience() throws Exception {
        MockHttpServletRequest login = new MockHttpServletRequest();
        String audience = UserverTokenAudience.website("regen-uuid");
        String otherAudience = UserverTokenAudience.website("nfirco-uuid");
        UserverHttpSession.save(login, audience, new UserverHttpSession.TokenPair("previous-user-token", null));
        UserverHttpSession.save(login, otherAudience, new UserverHttpSession.TokenPair("another-site-token", null));
        String sessionId = login.getSession().getId();
        login.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        resolver.resolveArgument(parameter("regenUser"), null, new ServletWebRequest(login), null);
        UserverSiteAccessTokenArgumentResolver.persistSession(login);

        MockHttpServletRequest followUp = new MockHttpServletRequest("GET", "/apim/action");
        followUp.setSession(login.getSession());
        assertThat(followUp.getSession().getId()).isNotEqualTo(sessionId);
        assertThat(UserverHttpSession.userverToken(followUp, audience)).isNull();
        assertThat(resolver.resolveArgument(parameter("regenUser"), null, new ServletWebRequest(followUp), null)
                .getAccessId()).isEqualTo("user-1");

        UserverHttpSession.clear(followUp.getSession(), audience);
        assertThat(UserverHttpSession.accessToken(followUp, audience)).isNull();
        assertThat(UserverHttpSession.userverToken(followUp, otherAudience)).isEqualTo("another-site-token");
    }

    @Test
    void neverPersistsUnverifiedOrAnonymousRequests() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThatThrownBy(() -> UserverSiteAccessTokenArgumentResolver.persistSession(request))
                .isInstanceOf(AccessControlException.class);

        resolver.resolveArgument(parameter("regenAnonymous"), null, new ServletWebRequest(request), null);
        assertThatThrownBy(() -> UserverSiteAccessTokenArgumentResolver.persistSession(request))
                .isInstanceOf(AccessControlException.class);
        assertThat(request.getSession(false)).isNull();
    }

    @Test
    void rejectsTokenSignedForAnotherSite() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Access-Authorization", token("nfirco-secret", "nfirco-uuid", Role.USER));

        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("regenUser"),
                null,
                new ServletWebRequest(request),
                null))
                .isInstanceOf(AccessControlException.class);
    }

    @Test
    void allowsMissingTokenOnlyWhenAnonymousRoleIsAllowed() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Userver-Device-Id", "device-1");
        AccessAuth auth = resolver.resolveArgument(
                parameter("regenAnonymous"),
                null,
                new ServletWebRequest(request),
                null);

        assertThat(auth.isAnonymous()).isTrue();
        assertThat(auth.getDeviceId()).isEqualTo("device-1");
    }

    @Test
    void suppliesDeviceIdForAuthenticatedRequestsWithoutAHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Access-Authorization", token("regen-secret", "regen-uuid", Role.USER));

        AccessAuth auth = resolver.resolveArgument(
                parameter("regenUser"),
                null,
                new ServletWebRequest(request),
                null);

        assertThat(java.util.UUID.fromString(auth.getDeviceId())).isNotNull();
    }

    @Test
    void expiredSessionFallsBackToAnonymousOnlyOnPublicRoutes() throws Exception {
        String audience = UserverTokenAudience.website("regen-uuid");
        String otherAudience = UserverTokenAudience.website("nfirco-uuid");
        String expiredToken = token("regen-secret", "regen-uuid", Instant.now().minusSeconds(3600), Role.USER);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public");
        request.addHeader("Userver-Device-Id", "device-1");
        UserverHttpSession.save(request, audience, new UserverHttpSession.TokenPair(null, expiredToken));
        UserverHttpSession.save(request, otherAudience, new UserverHttpSession.TokenPair("other-site-token", null));

        assertThatThrownBy(() -> resolver.resolveArgument(parameter("regenUser"), null, new ServletWebRequest(request), null))
                .isInstanceOfSatisfying(AccessControlException.class, error -> assertThat(error.getResult()).isEqualTo(AuthResult.EXPIRED));
        assertThat(UserverHttpSession.accessToken(request, audience)).isEqualTo(expiredToken);

        AccessAuth auth = resolver.resolveArgument(parameter("regenAnonymous"), null, new ServletWebRequest(request), null);

        assertThat(auth.isAnonymous()).isTrue();
        assertThat(auth.isAuthenticatedUser()).isFalse();
        assertThat(auth.getDeviceId()).isEqualTo("device-1");
        assertThat(UserverHttpSession.accessToken(request, audience)).isNull();
        assertThat(UserverHttpSession.userverToken(request, otherAudience)).isEqualTo("other-site-token");
    }

    @Test
    void expiredExplicitTokenIsStillRejectedOnPublicRoutes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/public");
        request.addHeader("Access-Authorization", token("regen-secret", "regen-uuid", Instant.now().minusSeconds(3600), Role.USER));

        assertThatThrownBy(() -> resolver.resolveArgument(parameter("regenAnonymous"), null, new ServletWebRequest(request), null))
                .isInstanceOfSatisfying(AccessControlException.class, error -> assertThat(error.getResult()).isEqualTo(AuthResult.EXPIRED));
    }

    @Test
    void rejectsUnknownSiteName() throws Exception {
        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("unknownSite"),
                null,
                new ServletWebRequest(new MockHttpServletRequest()),
                null))
                .isInstanceOf(AccessControlException.class);
    }

    @Test
    void usesBasicAuthorizationToObtainTheSiteAccessToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        AccessAuth auth = resolver.resolveArgument(
                parameter("regenUser"), null, new ServletWebRequest(request), null);

        assertThat(auth.getAccessId()).isEqualTo("user-1");
    }

    private MethodParameter parameter(String methodName) throws Exception {
        Method method = Fixture.class.getDeclaredMethod(methodName, AccessAuth.class);
        return new MethodParameter(method, 0);
    }

    private Userver site(String name, String tokenSecret) {
        UserverConfig config = UserverConfig.builder()
                .baseUrl("accounts.example.com")
                .websiteCredential(new UserverWebsiteCredential(1L, name + "-uuid", name + "-secret"))
                .userTokenSecret(tokenSecret)
                .build();
        return new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(name, config, new ConcurrentMapCacheManager()).build();
    }

    private String token(String secret, String websiteUuid, Role... roles) {
        return token(secret, websiteUuid, Instant.now().plusSeconds(3600), roles);
    }

    private String token(String secret, String websiteUuid, Instant expiresAt, Role... roles) {
        return JWT.create()
                .withAudience(UserverTokenAudience.website(websiteUuid))
                .withExpiresAt(Date.from(expiresAt))
                .withClaim("accessId", "user-1")
                .withArrayClaim("roles", Arrays.stream(roles).map(Role::name).toArray(String[]::new))
                .sign(Algorithm.HMAC256(secret));
    }

    private static final class Fixture {
        void regenAdmin(@UserverWebsiteUserAccessControl(site = "regen", role = Role.ADMIN) AccessAuth auth) {
        }

        void regenUser(@UserverWebsiteUserAccessControl(site = "regen", role = Role.USER) AccessAuth auth) {
        }

        void regenAnonymous(@UserverWebsiteUserAccessControl(site = "regen") AccessAuth auth) {
        }

        void unknownSite(@UserverWebsiteUserAccessControl(site = "missing") AccessAuth auth) {
        }
    }
}
