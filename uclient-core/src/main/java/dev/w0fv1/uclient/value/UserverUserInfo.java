package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.w0fv1.uclient.value.eunm.Gender;
import lombok.ToString;

import java.io.Serializable;

@Data
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UserverUserInfo implements Serializable {
    private Integer version = 1;
    private String uuid;
    private String accessId;
    private String username;
    private String avatar;
    private String nickname;
    private Gender gender;
    private String email;
    private String phone;

    public UserverUserInfo(String uuid, String accessId, String username, String avatar, String nickname, Gender gender, String email, String phone) {
        this.uuid = uuid;
        this.accessId = accessId;
        this.username = username;
        this.avatar = avatar;
        this.nickname = nickname;
        this.gender = gender;
        this.email = email;
        this.phone = phone;
    }

    public UserverUserInfo(String accessId, String username, String avatar, String nickname, Gender gender, String email, String phone) {
        this(null, accessId, username, avatar, nickname, gender, email, phone);
    }
}



