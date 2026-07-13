package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverMailMicrosoftAuthorizationData {
    private MailboxAuthType authType;
    private Boolean authorized;
    private OffsetDateTime accessTokenExpireTime;
}



