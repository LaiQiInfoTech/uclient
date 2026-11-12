package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverLoginData implements Serializable {
    private UserverUserInfo user;
    private String token;
    private Long expiration;
    private String accessToken;

    public UserverLoginData(UserverUserInfo user, String token, Long expiration) {
        this(user, token, expiration, null);
    }
}
