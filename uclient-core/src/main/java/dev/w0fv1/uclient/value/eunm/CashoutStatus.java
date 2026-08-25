package dev.w0fv1.uclient.value.eunm;

public enum CashoutStatus {
    PENDING("待处理"),
    PROCESSING("处理中"),
    SUCCESS("已完成"),
    REJECTED("已拒绝");

    private final String label;

    CashoutStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return this == PENDING || this == PROCESSING;
    }
}
