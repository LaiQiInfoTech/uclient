package dev.w0fv1.uclient.value;

public final class UserverTokenAudience {
    private static final String PLATFORM = "userver:platform";
    private static final String WEBSITE_PREFIX = "userver:website:";

    private UserverTokenAudience() {
    }

    public static String platform() {
        return PLATFORM;
    }

    public static String website(String websiteUuid) {
        if (websiteUuid == null || websiteUuid.isBlank()) {
            throw new IllegalArgumentException("websiteUuid is required");
        }
        return WEBSITE_PREFIX + websiteUuid.trim();
    }
}
