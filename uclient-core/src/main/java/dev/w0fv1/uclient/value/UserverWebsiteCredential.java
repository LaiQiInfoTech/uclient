package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverWebsiteCredential {
    private Long id;
    private String uuid;
    private String secret;

    public String authorization() {
        return "Basic " + Base64.getEncoder().encodeToString((uuid + ":" + secret).getBytes(StandardCharsets.UTF_8));
    }

    public boolean isValid() {
        return id != null && id > 0 && uuid != null && !uuid.isBlank() && secret != null && !secret.isBlank();
    }
}



