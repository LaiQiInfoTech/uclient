package dev.w0fv1.uclient.dto.user;

import dev.w0fv1.uclient.value.eunm.Role;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Set;

@Data
public class UpdateWebsiteUserRoles {
    @NotEmpty
    private Set<Role> roles;

    public UpdateWebsiteUserRoles() {
    }

    public UpdateWebsiteUserRoles(Set<Role> roles) {
        this.roles = roles;
    }
}
