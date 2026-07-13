package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.io.Serializable;

@Data
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UserverAccessToken implements Serializable {
    private Role[] roles;
    private String accessToken;
    private Long expiration;
}



