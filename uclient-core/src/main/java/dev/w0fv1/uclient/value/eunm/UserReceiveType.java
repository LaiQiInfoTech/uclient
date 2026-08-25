package dev.w0fv1.uclient.value.eunm;

public enum UserReceiveType {
    BANK_CARD("银行卡"),
    ALIPAY("支付宝"),
    WECHAT("微信");

    private final String label;

    UserReceiveType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
