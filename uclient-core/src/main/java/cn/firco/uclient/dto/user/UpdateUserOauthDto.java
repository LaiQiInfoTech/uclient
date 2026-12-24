package cn.firco.uclient.dto.user;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateUserOauthDto {
    @NotBlank
    private String code;

    @NotBlank
    private String state;
}



