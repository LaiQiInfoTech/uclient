package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

import java.util.Map;
import java.util.Objects;

public class UserverContext {
    private final UserverConfig userverConfig;
    private final UserverApiClient userverApiClient;
    private final UserverWebsiteCredential websiteCredential;

    public UserverContext(UserverConfig userverConfig, UserverApiClient userverApiClient) {
        this.userverConfig = Objects.requireNonNull(userverConfig, "userverConfig is required");
        this.userverApiClient = Objects.requireNonNull(userverApiClient, "userverApiClient is required");
        this.websiteCredential = userverConfig.getWebsiteCredential();
    }

    public UserverConfig userverConfig() {
        return userverConfig;
    }

    public UserverApiClient userverApiClient() {
        return userverApiClient;
    }

    public Map<String, String> authHeaders() {
        return Map.of("Authorization", "Bearer " + websiteCredential().getSecret());
    }

    public UserverWebsiteCredential websiteCredential() {
        if (websiteCredential == null) throw new IllegalStateException("Bind a website credential before using site APIs");
        return websiteCredential;
    }
}
