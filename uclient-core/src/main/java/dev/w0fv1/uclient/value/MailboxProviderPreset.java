package dev.w0fv1.uclient.value;

public enum MailboxProviderPreset {
    CUSTOM("自定义", null, null, true, null, null, true),
    QQ("QQ邮箱", "smtp.qq.com", 465, true, "imap.qq.com", 993, true),
    OUTLOOK("Outlook", "smtp-mail.outlook.com", 587, false, "outlook.office365.com", 993, true),
    GMAIL("Gmail", "smtp.gmail.com", 465, true, "imap.gmail.com", 993, true),
    NETEASE_163("163邮箱", "smtp.163.com", 465, true, "imap.163.com", 993, true),
    NETEASE_126("126邮箱", "smtp.126.com", 465, true, "imap.126.com", 993, true),
    YAHOO("Yahoo Mail", "smtp.mail.yahoo.com", 465, true, "imap.mail.yahoo.com", 993, true),
    ICLOUD("iCloud", "smtp.mail.me.com", 587, false, "imap.mail.me.com", 993, true),
    STALWART_MAIL("xfirco Stalwart Mail", null, null, true, null, null, true);

    private final String label;
    private final String smtpHost;
    private final Integer smtpPort;
    private final Boolean smtpSsl;
    private final String imapHost;
    private final Integer imapPort;
    private final Boolean imapSsl;

    MailboxProviderPreset(
            String label,
            String smtpHost,
            Integer smtpPort,
            Boolean smtpSsl,
            String imapHost,
            Integer imapPort,
            Boolean imapSsl
    ) {
        this.label = label;
        this.smtpHost = smtpHost;
        this.smtpPort = smtpPort;
        this.smtpSsl = smtpSsl;
        this.imapHost = imapHost;
        this.imapPort = imapPort;
        this.imapSsl = imapSsl;
    }

    public String getLabel() {
        return label;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public Integer getSmtpPort() {
        return smtpPort;
    }

    public Boolean getSmtpSsl() {
        return smtpSsl;
    }

    public String getImapHost() {
        return imapHost;
    }

    public Integer getImapPort() {
        return imapPort;
    }

    public Boolean getImapSsl() {
        return imapSsl;
    }

    public boolean isCustom() {
        return this == CUSTOM;
    }

    public static MailboxProviderPreset normalize(MailboxProviderPreset preset) {
        return preset == null ? CUSTOM : preset;
    }
}



