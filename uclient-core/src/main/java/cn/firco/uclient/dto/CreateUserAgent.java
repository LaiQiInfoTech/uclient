package cn.firco.uclient.dto;

import cn.firco.uclient.value.AgentPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserAgent(@NotBlank @Size(max = 100) String name, @NotNull AgentPermission permission) {
}
