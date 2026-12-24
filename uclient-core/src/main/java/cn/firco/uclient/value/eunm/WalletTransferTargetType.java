package cn.firco.uclient.value.eunm;

public enum WalletTransferTargetType {
    USER("用户"),
    WEBSITE("站点");

    private final String label;

    WalletTransferTargetType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
