package dev.w0fv1.uclient;

import jakarta.validation.constraints.NotBlank;

public record UserverSiteProvisionRequest(
        @NotBlank String key,
        @NotBlank String title,
        @NotBlank String description,
        @NotBlank String domain,
        @NotBlank String callbackPathPrefix) {
}
