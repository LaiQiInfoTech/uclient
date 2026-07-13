package dev.w0fv1.uclient.value;

public enum MailboxAuthType {
    PASSWORD("密码"),
    MICROSOFT_OAUTH("Microsoft OAuth");

    private final String label;

    MailboxAuthType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isMicrosoftOAuth() {
        return this == MICROSOFT_OAUTH;
    }

    public static MailboxAuthType resolve(MailboxAuthType authType, MailboxProviderPreset providerPreset) {
        if (MailboxProviderPreset.normalize(providerPreset) == MailboxProviderPreset.OUTLOOK) {
            return MICROSOFT_OAUTH;
        }
        if (authType != null) {
            return authType;
        }
        return PASSWORD;
    }
}



