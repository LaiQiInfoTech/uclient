package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.PayType;
import dev.w0fv1.uclient.value.eunm.PaymentType;
import dev.w0fv1.uclient.value.eunm.PaymentStatus;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@ToString
@NoArgsConstructor
public class UserverWebsitePayment {

    private String uuid;
    private String key;
    private String orderId;
    private String goodsId;
    private String userAccessId;
    private Long websiteId;
    private String goodsName;
    private BigDecimal orderAmount;
    private BigDecimal receiptAmount;
    private BigDecimal websiteShareRate;
    private BigDecimal websiteAmount;
    private BigDecimal refundAmount;
    private BigDecimal reservedRefundAmount;

    private PayType payType;
    private PaymentStatus paymentStatus;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
    private OffsetDateTime expiresAt;
    private OffsetDateTime payableUntil;
    private boolean payable;
    private String returnUrl;
    private Boolean online;

    private String paymentUrl;

    public PaymentType getPaymentType() {
        return PaymentType.fromPayType(payType);
    }

    public void setPaymentType(PaymentType paymentType) {
        this.payType = paymentType == null ? null : paymentType.toPayType();
    }

    public boolean isOnline() {
        return !Boolean.FALSE.equals(online);
    }
}



