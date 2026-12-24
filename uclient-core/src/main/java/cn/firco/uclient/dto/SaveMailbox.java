package cn.firco.uclient.dto;

import cn.firco.uclient.value.MailboxAuthType;
import cn.firco.uclient.value.MailboxProviderPreset;
import cn.firco.uclient.value.MailboxProviderPresetAware;
import cn.firco.uclient.value.eunm.Status;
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
    private MailboxProviderPreset providerPreset;
    private MailboxAuthType authType;
    private String capability;
    private Boolean listenerEnabled;
    private String listenerFolder;
    private String contentTemplate;
    private Boolean healthCheckExcluded;
    private Status status;
}
