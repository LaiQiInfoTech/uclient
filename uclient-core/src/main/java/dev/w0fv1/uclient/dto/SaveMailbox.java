package dev.w0fv1.uclient.dto;

import dev.w0fv1.uclient.value.MailboxAuthType;
import dev.w0fv1.uclient.value.MailboxProviderPreset;
import dev.w0fv1.uclient.value.MailboxProviderPresetAware;
import dev.w0fv1.uclient.value.eunm.Status;
import lombok.Data;

@Data
public class SaveMailbox implements MailboxProviderPresetAware {
    private Long id;
    private String key;
    private String name;
    private String emailAddress;
    private String username;
    private String password;
    private String fromName;
    private String smtpHost;
    private Integer smtpPort;
    private Boolean smtpSsl;
    private String imapHost;
    private Integer imapPort;
    private Boolean imapSsl;
    private MailboxProviderPreset providerPreset = MailboxProviderPreset.CUSTOM;
    private MailboxAuthType authType;
    private String capability;
    private Boolean listenerEnabled;
    private String listenerFolder;
    private String contentTemplate;
    private Boolean healthCheckExcluded;
    private Status status;
}



