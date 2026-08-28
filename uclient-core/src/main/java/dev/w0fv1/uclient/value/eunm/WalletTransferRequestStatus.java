package dev.w0fv1.uclient.value.eunm;

public enum WalletTransferRequestStatus {
    PENDING_APPROVAL("待审批"),
    WAITING_FUNDS("等待资金"),
    COMPLETED("已完成"),
    REJECTED("已拒绝"),
    CANCELLED("已取消");

    private final String label;

    WalletTransferRequestStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
