package dev.w0fv1.uclient.karvl;

public record KarvlAuthorization(String sessionId) {
    public static final String SESSION_PATTERN = "[A-Za-z0-9,-]{1,128}";

    public KarvlAuthorization {
        if (sessionId == null || !sessionId.matches(SESSION_PATTERN)) {
            throw new IllegalArgumentException("Karvl 授权格式无效");
        }
    }

    @Override
    public String toString() {
        return "KarvlAuthorization[redacted]";
    }
}
