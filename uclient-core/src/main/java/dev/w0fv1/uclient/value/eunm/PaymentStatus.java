package dev.w0fv1.uclient.value.eunm;

import lombok.Getter;

@Getter
public enum PaymentStatus {
    WAITING_PAYMENT("待支付", 0),
    PAYMENT_FAILED("支付失败", 1),
    PAYMENT_SUCCESS("已支付", 2);

    private final String text;
    private final int order;

    PaymentStatus(String text, int order) {
        this.text = text;
        this.order = order;
    }

    public Boolean isPaymentSuccess() {
        return this.equals(PAYMENT_SUCCESS);
    }

    public boolean canAdvanceTo(PaymentStatus next) {
        return next != null && next.order >= this.order;
    }
}




