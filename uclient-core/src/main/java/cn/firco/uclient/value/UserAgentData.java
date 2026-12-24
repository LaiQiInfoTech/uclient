package cn.firco.uclient.value;

import java.time.OffsetDateTime;

public record UserAgentData(String uuid, String name, boolean enabled, AgentPermission permission,
                            OffsetDateTime createdTime) {
}
