package dev.w0fv1.uclient.dto;

import dev.w0fv1.uclient.value.AgentPermission;
import jakarta.validation.constraints.NotNull;

public record AuthorizeUserAgent(@NotNull AgentPermission permission) {
}
