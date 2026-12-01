package dev.w0fv1.uclient.dto;

import dev.w0fv1.uclient.value.eunm.PaymentTerm;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString
@NoArgsConstructor
public class CreatePayment {
    @NotBlank
    @Size(max = 256)
    private String orderId;
    @Size(max = 255)
    private String key;
    @NotNull
    private PaymentTerm paymentTerm = PaymentTerm.SHORT;
    @Size(max = 2048)
    private String restartUrl;

    @Size(max = 256)
    private String userAccessId;

    @NotBlank
    @Size(max = 256)
    private String goodsId;

    @NotBlank
    @Size(max = 256)
    private String goodsName;

    @Size(max = 2048)
    private String returnUrl;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal amount;

    @DecimalMin("0.0000")
    @DecimalMax("1.0000")
    @Digits(integer = 1, fraction = 4)
    private BigDecimal websiteShareRate;

    @Size(max = 256)
    private String wechatOpenId;

    @Size(max = 64)
    private String clientIp;
    private Boolean anonymous;
    private Boolean isOnline = true;

    public CreatePayment(String orderId, String accessId, String goodsId, String goodsName, String returnUrl, BigDecimal amount, String wechatOpenId, String clientIp) {
        this.orderId = orderId;
        this.userAccessId = accessId;
        this.goodsId = goodsId;
        this.goodsName = goodsName;
        this.returnUrl = returnUrl;
        this.amount = amount;

        this.wechatOpenId = wechatOpenId;
        this.clientIp = clientIp;
    }

    public CreatePayment(String orderId, String goodsId, String goodsName, BigDecimal amount, String returnUrl, String wechatOpenId, String clientIp) {
        this.orderId = orderId;
        this.goodsId = goodsId;
        this.goodsName = goodsName;
        this.returnUrl = returnUrl;
        this.amount = amount;

        this.wechatOpenId = wechatOpenId;
        this.clientIp = clientIp;
    }

    public boolean isAnonymous() {
        return Boolean.TRUE.equals(anonymous);
    }

    public boolean isOnline() {
        return !Boolean.FALSE.equals(isOnline);
    }
}



