package dev.w0fv1.uclient.dto.user;

import dev.w0fv1.uclient.value.eunm.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateUserverUser {
    @NotBlank
    @Size(max = 256)
    private String username;

    @NotBlank
    @Size(max = 256)
    private String password;

    @Size(max = 256)
    private String nickname;

    @Size(max = 256)
    private String email;

    @Size(max = 64)
    private String phone;

    private List<Role> roles;
}
