package dev.w0fv1.uclient.dto.user;

import dev.w0fv1.uclient.value.eunm.Gender;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateUserInfoDto {
    private String nickname;
    private Gender gender;
    private Long avatarImageId;
}



