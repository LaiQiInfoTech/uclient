package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.w0fv1.uclient.value.eunm.PaymentStatus;
import dev.w0fv1.uclient.value.eunm.PaymentType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserverPaymentNotify {
    private Integer version = 1;

    private String goodsId;

    private String orderId;

    private String userAccessId;

    private String goodsName;

    private BigDecimal orderAmount;

    private BigDecimal receiptAmount;

    private BigDecimal websiteShareRate;

    private BigDecimal websiteAmount;

    private BigDecimal refundAmount;

    private PaymentStatus paymentStatus;

    private PaymentType paymentType;

    public UserverPaymentNotify(UserverWebsitePayment userverWebsitePayment) {
        this.goodsId = userverWebsitePayment.getGoodsId();
        this.orderId = userverWebsitePayment.getOrderId();
        this.userAccessId = userverWebsitePayment.getUserAccessId();
        this.goodsName = userverWebsitePayment.getGoodsName();
        this.orderAmount = userverWebsitePayment.getOrderAmount();
        this.receiptAmount = userverWebsitePayment.getReceiptAmount();
        this.websiteShareRate = userverWebsitePayment.getWebsiteShareRate();
        this.websiteAmount = userverWebsitePayment.getWebsiteAmount();
        this.refundAmount = userverWebsitePayment.getRefundAmount();
        this.paymentStatus = userverWebsitePayment.getPaymentStatus();
        this.paymentType = userverWebsitePayment.getPaymentType();
    }
}



