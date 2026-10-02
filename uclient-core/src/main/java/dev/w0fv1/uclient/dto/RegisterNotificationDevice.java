package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterNotificationDevice(
        @NotBlank @Size(max = 64) String application,
        @NotBlank @Size(max = 64) String installation,
        @NotBlank @Size(max = 255) String token,
        boolean enabled,
        @jakarta.validation.constraints.NotEmpty java.util.Set<@NotBlank @Size(max = 64) String> channels) {
}
