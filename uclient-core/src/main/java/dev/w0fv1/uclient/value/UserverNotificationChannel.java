package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Role;
import java.util.UUID;

public record UserverNotificationChannel(UUID id, String key, String name, Role requiredRole) {
    public static final String FRONTEND = "frontend";
    public static final String BACKEND = "backend";
}
