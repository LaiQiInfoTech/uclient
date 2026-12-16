package dev.w0fv1.uclient.spring;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import java.util.Collections;

import static org.assertj.core.api.Assertions.*;

class UserverHttpSessionTest {
    @Test
    void scopeIsolationHeaderPrecedenceAndScopedLogout() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/pagew/w/1/article/a");
        UserverHttpSession.save(request, "site-a", new UserverHttpSession.TokenPair("internal-a", "access-a"));
        UserverHttpSession.save(request, "site-b", new UserverHttpSession.TokenPair("internal-b", "access-b"));
        assertThat(UserverHttpSession.accessToken(request, "site-a")).isEqualTo("access-a");
        assertThat(UserverHttpSession.accessToken(request, "site-b")).isEqualTo("access-b");
        assertThat(UserverHttpSession.accessToken(request, "site-c")).isNull();
        request.addHeader("Access-Authorization", "invalid-explicit-token");
        assertThat(UserverHttpSession.accessToken(request, "site-a")).isEqualTo("invalid-explicit-token");
        request.removeHeader("Access-Authorization");
        UserverHttpSession.clear(request, "site-a");
        assertThat(UserverHttpSession.accessToken(request, "site-a")).isNull();
        assertThat(UserverHttpSession.accessToken(request, "site-b")).isEqualTo("access-b");
    }

    @Test
    void cookieAuthenticatedWritesRequireSameOriginButExplicitHeadersRemainUsable() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/w/1/test");
        UserverHttpSession.save(request, "site", new UserverHttpSession.TokenPair("internal", "access"));
        assertThatThrownBy(() -> UserverHttpSession.accessToken(request, "site")).isInstanceOf(dev.w0fv1.uclient.authorizer.AccessControlException.class);
        request.addHeader("Origin", "http://localhost");
        assertThat(UserverHttpSession.accessToken(request, "site")).isEqualTo("access");
        request.removeHeader("Origin");
        request.addHeader("Access-Authorization", "explicit");
        assertThat(UserverHttpSession.accessToken(request, "site")).isEqualTo("explicit");
    }
    @Test
    void persistsTokensUnderStableSessionKeys() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
        MockHttpSession session = new MockHttpSession();
        request.setSession(session);

        UserverHttpSession.save(request, "website:example", new UserverHttpSession.TokenPair("platform", "access"));

        assertThat(Collections.list(session.getAttributeNames())).containsExactlyInAnyOrder(
                "userver.session.platform-token:website:example", "userver.session.access-token:website:example");
        assertThat(session.getAttribute("userver.session.platform-token:website:example")).isEqualTo("platform");
        assertThat(session.getAttribute("userver.session.access-token:website:example")).isEqualTo("access");
        assertThat(UserverHttpSession.userverToken(request, "website:example")).isEqualTo("platform");
        assertThat(UserverHttpSession.accessToken(request, "website:example")).isEqualTo("access");

        UserverHttpSession.clear(request, "website:example");

        assertThat(Collections.list(session.getAttributeNames())).isEmpty();
    }
}
