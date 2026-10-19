package dev.w0fv1.uclient.spring;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.authorizer.AccessAuth;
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

import java.lang.reflect.Method;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverSiteAccessTokenArgumentResolverTest {
    private final UserverSite regenSite = site("regen", "regen-secret");
    private final UserverSiteAccessTokenArgumentResolver resolver =
            new UserverSiteAccessTokenArgumentResolver(List.of(site("nfirco", "nfirco-secret"), regenSite),
                    (site, authorization) -> Result.success(new UserverLoginData(
                            null, token("regen-secret", "regen-uuid", Role.USER), 3600L)));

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
    void rejectsUnknownSiteName() throws Exception {
        assertThatThrownBy(() -> resolver.resolveArgument(
                parameter("unknownSite"),
                null,
                new ServletWebRequest(new MockHttpServletRequest()),
                null))
                .isInstanceOf(AccessControlException.class);
    }

    @Test
    void usesBasicAuthorizationToObtainAUserverToken() throws Exception {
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

    private UserverSite site(String name, String tokenSecret) {
        UserverConfig config = UserverConfig.builder()
                .baseUrl("accounts.example.com")
                .websiteCredential(new UserverWebsiteCredential(1L, name + "-uuid", name + "-secret"))
                .userTokenSecret(tokenSecret)
                .build();
        return UserverSite.builder(name, config, new ConcurrentMapCacheManager()).build();
    }

    private String token(String secret, String websiteUuid, Role... roles) {
        return JWT.create()
                .withAudience(UserverTokenAudience.website(websiteUuid))
                .withExpiresAt(Date.from(Instant.now().plusSeconds(3600)))
                .withClaim("accessId", "user-1")
                .withArrayClaim("roles", Arrays.stream(roles).map(Role::name).toArray(String[]::new))
                .sign(Algorithm.HMAC256(secret));
    }

    private static final class Fixture {
        void regenUser(@UserverAccess(site = "regen", role = Role.USER) AccessAuth auth) {
        }

        void regenAnonymous(@UserverAccess(site = "regen") AccessAuth auth) {
        }

        void unknownSite(@UserverAccess(site = "missing") AccessAuth auth) {
        }
    }
}
