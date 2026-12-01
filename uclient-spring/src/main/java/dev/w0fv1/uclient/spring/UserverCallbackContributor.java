package dev.w0fv1.uclient.spring;

import java.util.Objects;
import java.util.function.Consumer;

public record UserverCallbackContributor(
        String siteName,
        Consumer<UserverSiteCallbackRegistry> contribution) {

    public UserverCallbackContributor {
        if (siteName == null || siteName.isBlank()) {
            throw new IllegalArgumentException("siteName is required");
        }
        contribution = Objects.requireNonNull(contribution, "contribution is required");
    }

    public static UserverCallbackContributor forSite(
            String siteName,
            Consumer<UserverSiteCallbackRegistry> contribution) {
        return new UserverCallbackContributor(siteName, contribution);
    }
}
