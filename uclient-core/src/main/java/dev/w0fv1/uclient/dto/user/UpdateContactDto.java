package dev.w0fv1.uclient.dto.user;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateContactDto {

    private String oldContact;

    private String oldCode;

    @NotNull
    private String newContact;

    @NotNull
    private String newCode;
}



