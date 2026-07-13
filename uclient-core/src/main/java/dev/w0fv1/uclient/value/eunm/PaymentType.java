package dev.w0fv1.uclient.value.eunm;

public enum PaymentType {
    ALIPAY_PC_WEB_PAY,
    ALIPAY_PHONE_WEB_PAY,

    WECHAT_JSAPI_PAY,
    WECHAT_NATIVE_PAY,
    WECHAT_H5_PAY,
    WECHAT_MINIAPP_PAY,

    BANK,
    CASH,
    POINTS,
    OTHER;

    public boolean isAlipay() {
        return this == ALIPAY_PC_WEB_PAY || this == ALIPAY_PHONE_WEB_PAY;
    }

    public boolean isWechat() {
        return this.name().startsWith("WECHAT_");
    }

    public boolean isWechatJsapi() {
        return this == WECHAT_JSAPI_PAY;
    }

    public boolean isWechatNative() {
        return this == WECHAT_NATIVE_PAY;
    }

    public boolean isWechatH5() {
        return this == WECHAT_H5_PAY;
    }

    public boolean isWechatMiniApp() {
        return this == WECHAT_MINIAPP_PAY;
    }

    public boolean isWeb() {
        return this == ALIPAY_PC_WEB_PAY
                || this == ALIPAY_PHONE_WEB_PAY
                || this == WECHAT_H5_PAY;
    }

    public PayType toPayType() {
        return PayType.valueOf(name());
    }

    public static PaymentType fromPayType(PayType payType) {
        if (payType == null) return null;
        return PaymentType.valueOf(payType.name());
    }
}




