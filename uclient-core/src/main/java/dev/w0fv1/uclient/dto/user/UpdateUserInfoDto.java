package dev.w0fv1.uclient.dto.user;

import dev.w0fv1.uclient.value.eunm.Gender;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.PastOrPresent;
import java.time.LocalDate;
import java.util.Optional;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UpdateUserInfoDto {
    private String nickname;
    private Gender gender;
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Optional<@PastOrPresent LocalDate> birthDate;
    private Long avatarImageId;
}



