package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Data
@NoArgsConstructor

public class VerifyCodeDto {
    @NonNull
    private String code;
    @NotBlank
    @Size(max = 256)
    private String contact;
    @Size(max = 256)
    private String sessionId;
}



