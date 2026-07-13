package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.w0fv1.uclient.value.eunm.Status;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserverMailboxData {
    private Long id;
    private String uuid;
    private String key;
    private Long websiteId;
    private String name;
    private String emailAddress;
    private String username;
    private String fromName;
    private String smtpHost;
    private Integer smtpPort;
    private Boolean smtpSsl;
    private String imapHost;
    private Integer imapPort;
    private Boolean imapSsl;
    private MailboxProviderPreset providerPreset;
    private MailboxAuthType authType;
    private String capability;
    private Boolean listenerEnabled;
    private String listenerFolder;
    private String contentTemplate;
    private OffsetDateTime lastSendTime;
    private OffsetDateTime lastReceiveTime;
    private OffsetDateTime lastSyncTime;
    private String lastError;
    private Boolean healthCheckExcluded;
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
}



