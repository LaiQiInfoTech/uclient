package cn.firco.uclient.dto;

import cn.firco.uclient.value.AgentPermission;
import jakarta.validation.constraints.NotNull;

public record AuthorizeUserAgent(@NotNull AgentPermission permission) {
}
