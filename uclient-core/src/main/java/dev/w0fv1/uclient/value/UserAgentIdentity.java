package dev.w0fv1.uclient.value;

import java.util.Objects;

public record UserAgentIdentity(String uuid, String ownerAccessId, long websiteId, String name,
                                AgentPermission permission) {
    public UserAgentIdentity {
        Objects.requireNonNull(uuid);
        Objects.requireNonNull(ownerAccessId);
        Objects.requireNonNull(name);
        Objects.requireNonNull(permission);
    }

    public void requireWrite() {
        if (!permission.allowsWrite()) {
            throw new IllegalArgumentException("Agent 仅有本站读取权限");
        }
    }
}
