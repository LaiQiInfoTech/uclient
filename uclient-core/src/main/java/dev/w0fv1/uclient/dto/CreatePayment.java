package dev.w0fv1.uclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString
@NoArgsConstructor
public class CreatePayment {
    private String orderId;
    private String userAccessId;
    private String goodsId;
    private String goodsName;
    private String returnUrl;
    private BigDecimal amount;

    private String wechatOpenId;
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



