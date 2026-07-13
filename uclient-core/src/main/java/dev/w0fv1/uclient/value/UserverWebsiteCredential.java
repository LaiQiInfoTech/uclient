package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWebsiteCredential {
    private Long id;
    private String uuid;
    private String secret;

    public boolean isValid() {
        return id != null && id > 0 && uuid != null && !uuid.isBlank() && secret != null && !secret.isBlank();
    }
}



