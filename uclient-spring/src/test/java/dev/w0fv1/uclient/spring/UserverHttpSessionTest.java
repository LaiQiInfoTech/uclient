package dev.w0fv1.uclient.spring;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import java.util.Collections;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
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
    void leavesTheOldSerializedSessionAttributeUnreadAndPersistsOnlyStrings() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/");
        MockHttpSession session = spy(new MockHttpSession());
        String legacyKey = UserverHttpSession.class.getName() + ".website:legacy";
        session.setAttribute(legacyKey, "serialized token record");
        doThrow(new IllegalStateException("Legacy token record cannot be deserialized"))
                .when(session).getAttribute(legacyKey);
        request.setSession(session);
        assertThat(UserverHttpSession.accessToken(request, "website:legacy")).isNull();
        verify(session, never()).getAttribute(legacyKey);

        UserverHttpSession.save(request, "website:legacy", new UserverHttpSession.TokenPair("platform", "access"));

        assertThat(Collections.list(session.getAttributeNames())).filteredOn(key -> !key.equals(legacyKey)).hasSize(2)
                .extracting(session::getAttribute).containsExactlyInAnyOrder("platform", "access");
        assertThat(UserverHttpSession.userverToken(request, "website:legacy")).isEqualTo("platform");
        assertThat(UserverHttpSession.accessToken(request, "website:legacy")).isEqualTo("access");
        UserverHttpSession.clear(request, "website:legacy");
        assertThat(Collections.list(session.getAttributeNames())).containsExactly(legacyKey);
        verify(session, never()).getAttribute(legacyKey);
    }
}
