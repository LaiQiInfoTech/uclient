package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverMailMicrosoftAuthorizationStartData {
    private String authorizationUrl;
    private String expectedMailbox;
    private String message;
    private Integer expiresInSeconds;
}



