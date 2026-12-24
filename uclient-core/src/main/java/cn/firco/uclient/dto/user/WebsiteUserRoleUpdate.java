package cn.firco.uclient.dto.user;

import cn.firco.uclient.value.eunm.Role;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class WebsiteUserRoleUpdate {
    @NotEmpty
    private Set<Role> roles;

    public WebsiteUserRoleUpdate() {
    }

    public WebsiteUserRoleUpdate(Set<Role> roles) {
        this.roles = roles;
    }
}
