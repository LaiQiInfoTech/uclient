package dev.w0fv1.uclient.value.eunm;

import lombok.Getter;

@Getter
public enum RefundStatus {
    PROCESSING("退款中"),
    MANUAL_REQUIRED("待人工退款"),
    SUCCESS("退款成功"),
    FAILED("退款失败");

    private final String text;

    RefundStatus(String text) {
        this.text = text;
    }
}



