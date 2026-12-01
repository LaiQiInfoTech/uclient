package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.value.UserverRequestHeader;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.net.URI;
import java.util.Objects;
import java.util.Set;

public final class UserverHttpSession {
    private static final String PREFIX = UserverHttpSession.class.getName() + ".";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private UserverHttpSession() {}

    public record TokenPair(String userverToken, String accessToken) implements Serializable {}

    public static void save(HttpServletRequest request, String audience, TokenPair tokens) {
        Objects.requireNonNull(audience);
        Objects.requireNonNull(tokens);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        session.setAttribute(PREFIX + audience, tokens);
    }

    public static void clear(HttpServletRequest request, String audience) {
        clear(request.getSession(false), audience);
    }

    public static void clear(HttpSession session, String audience) {
        if (session != null) session.removeAttribute(PREFIX + Objects.requireNonNull(audience));
    }

    public static String userverToken(HttpServletRequest request, String audience) {
        return resolve(request, audience, "Authorization", true);
    }

    public static String accessToken(HttpServletRequest request, String audience) {
        return resolve(request, audience, UserverRequestHeader.ACCESS_AUTHORIZATION, false);
    }

    private static String resolve(HttpServletRequest request, String audience, String header, boolean userver) {
        String explicit = request.getHeader(header);
        if (explicit != null) return explicit;
        HttpSession session = request.getSession(false);
        if (session == null || audience == null || !(session.getAttribute(PREFIX + audience) instanceof TokenPair tokens)) return null;
        String token = userver ? tokens.userverToken() : tokens.accessToken();
        if (token != null && !SAFE_METHODS.contains(request.getMethod())) requireSameOrigin(request);
        return token;
    }

    public static void requireSameOrigin(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        try {
            URI uri = origin == null ? null : URI.create(origin);
            int port = uri == null ? -1 : uri.getPort() != -1 ? uri.getPort() : "https".equals(uri.getScheme()) ? 443 : 80;
            if (uri != null && Objects.equals(uri.getScheme(), request.getScheme())
                    && Objects.equals(uri.getHost(), request.getServerName()) && port == request.getServerPort()
                    && uri.getRawUserInfo() == null && (uri.getPath() == null || uri.getPath().isEmpty())
                    && uri.getQuery() == null && uri.getFragment() == null) return;
        } catch (IllegalArgumentException ignored) {
        }
        throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
    }
}
