package cn.firco.uclient.dto;

import cn.firco.uclient.validation.NotificationChannelKey;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RegisterNotificationDevice(
        @NotBlank @Size(max = 64) String application,
        @NotBlank @Size(max = 64) String installation,
        @NotBlank @Size(max = 255) String token,
        boolean enabled,
        @NotEmpty Set<@NotNull @NotificationChannelKey String> channels) {
}
