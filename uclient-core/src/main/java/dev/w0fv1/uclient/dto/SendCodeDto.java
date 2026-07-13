package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import dev.w0fv1.uclient.value.eunm.VerificationCodeScene;

@Data
@NoArgsConstructor
public class SendCodeDto {
    @NotBlank
    @Size(max = 256)
    private String contact;

    @NotNull
    private VerificationCodeScene scene = VerificationCodeScene.LOGIN_REGISTER;
}



