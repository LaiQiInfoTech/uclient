package dev.w0fv1.uclient.value.eunm;

public enum WalletTransactionType {
    PAYMENT_COLLECTION("支付收款"),
    WEBSITE_SETTLEMENT("站点结算"),
    POINT_RECHARGE("U点充值"),
    PAYMENT_REFUND("支付退款"),
    WEBSITE_REFUND("站点退款"),
    WEBSITE_REBATE("站点返利"),
    WEBSITE_TRANSFER("站点转账"),
    CASHOUT("提现"),
    CASHOUT_REFUND("提现退回"),
    MANUAL_ADJUSTMENT("人工调账"),
    OPENING_BALANCE("期初U点");

    private final String label;

    WalletTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
