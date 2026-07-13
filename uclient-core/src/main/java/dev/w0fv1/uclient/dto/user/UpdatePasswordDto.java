package dev.w0fv1.uclient.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdatePasswordDto {
    @NotNull
    private String password;
    @NotNull
    private String contact;
    @NotNull
    private String code;
}



