package dev.w0fv1.uclient.util;

import org.apache.commons.lang3.Strings;

public final class HttpContentLogText {
    private HttpContentLogText() {
    }

    public static String escapeNullCharacters(String value) {
        return Strings.CS.replace(value, "\u0000", "\\u0000");
    }
}
