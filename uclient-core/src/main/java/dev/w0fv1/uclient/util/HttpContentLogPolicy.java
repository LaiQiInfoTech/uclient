package dev.w0fv1.uclient.util;

public final class HttpContentLogPolicy {
    private static final String TRACK_PATH_SUFFIX = "/userver/track";

    private HttpContentLogPolicy() {
    }

    public static boolean shouldCapturePath(String path) {
        if (path == null || !path.startsWith("/api/")) {
            return false;
        }
        return !path.endsWith(TRACK_PATH_SUFFIX);
    }

    public static boolean shouldRecord(String path, Integer status) {
        return shouldCapturePath(path) && status != null && status >= 100 && status < 400;
    }
}
