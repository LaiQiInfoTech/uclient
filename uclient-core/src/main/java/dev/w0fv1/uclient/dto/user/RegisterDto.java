package dev.w0fv1.uclient.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RegisterDto {
    @NotBlank
    private String contact;
    private String password;
    @NotNull
    private String code;
    @Null
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,16}$", message = "用户名只能包含字母、数字和下划线，长度为4-16位")
    private String username;

    public RegisterDto(String contact, String code, String password) {
        this.contact = contact;
        this.password = password;
        this.code = code;
    }

    public RegisterDto(String contact, String code, String password, Long invitationCode) {
        this.contact = contact;
        this.password = password;
        this.code = code;
    }
}



