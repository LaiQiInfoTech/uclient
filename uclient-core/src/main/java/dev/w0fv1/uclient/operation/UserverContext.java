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
        this.websiteCredential = Objects.requireNonNull(userverConfig.getWebsiteCredential(), "websiteCredential is required");
    }

    public UserverConfig userverConfig() {
        return userverConfig;
    }

    public UserverApiClient userverApiClient() {
        return userverApiClient;
    }

    public Map<String, String> authHeaders() {
        return Map.of(
                "Website-Uuid", websiteCredential.getUuid(),
                "Website-Secret", websiteCredential.getSecret()
        );
    }

    public UserverWebsiteCredential websiteCredential() {
        return websiteCredential;
    }
}
