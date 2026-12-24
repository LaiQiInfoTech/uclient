package cn.firco.uclient.value;

import cn.firco.uclient.value.eunm.Role;
import cn.firco.uclient.value.eunm.Status;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Set;

public record UserverUserUpdate(
        UserverUserInfo user,
        Set<Role> roles,
        Status userStatus,
        Status websiteUserStatus,
        OffsetDateTime updatedTime
) implements Serializable {
    public UserverUserUpdate {
        roles = Set.copyOf(roles);
    }
}
