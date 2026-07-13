package dev.w0fv1.uclient.value;

public interface MailboxProviderPresetAware {
    MailboxProviderPreset getProviderPreset();

    String getSmtpHost();

    Integer getSmtpPort();

    Boolean getSmtpSsl();

    String getImapHost();

    Integer getImapPort();

    Boolean getImapSsl();

    void setProviderPreset(MailboxProviderPreset providerPreset);

    void setSmtpHost(String smtpHost);

    void setSmtpPort(Integer smtpPort);

    void setSmtpSsl(Boolean smtpSsl);

    void setImapHost(String imapHost);

    void setImapPort(Integer imapPort);

    void setImapSsl(Boolean imapSsl);

    default MailboxProviderPreset normalizeProviderPreset() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        setProviderPreset(preset);
        return preset;
    }

    default boolean isCustomProviderPreset() {
        return normalizeProviderPreset().isCustom();
    }

    default void applyProviderPreset() {
        MailboxProviderPreset preset = normalizeProviderPreset();
        if (preset.isCustom()) {
            return;
        }
        setSmtpHost(preset.getSmtpHost());
        setSmtpPort(preset.getSmtpPort());
        setSmtpSsl(preset.getSmtpSsl());
        setImapHost(preset.getImapHost());
        setImapPort(preset.getImapPort());
        setImapSsl(preset.getImapSsl());
    }

    default String resolvedSmtpHost() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getSmtpHost() : preset.getSmtpHost();
    }

    default Integer resolvedSmtpPort() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getSmtpPort() : preset.getSmtpPort();
    }

    default Boolean resolvedSmtpSsl() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getSmtpSsl() : preset.getSmtpSsl();
    }

    default String resolvedImapHost() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getImapHost() : preset.getImapHost();
    }

    default Integer resolvedImapPort() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getImapPort() : preset.getImapPort();
    }

    default Boolean resolvedImapSsl() {
        MailboxProviderPreset preset = MailboxProviderPreset.normalize(getProviderPreset());
        return preset.isCustom() ? getImapSsl() : preset.getImapSsl();
    }
}



