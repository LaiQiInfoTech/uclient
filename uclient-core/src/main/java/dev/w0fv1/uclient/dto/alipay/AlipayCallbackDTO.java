package dev.w0fv1.uclient.dto.alipay;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Date;

@Data
@NoArgsConstructor
public class AlipayCallbackDTO {
    // 通知发送时间，格式为 yyyy-MM-dd HH:mm:ss
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC+8")
    private Date notify_time;

    // 通知类型
    private String notify_type;

    // 通知校验 ID
    private String notify_id;

    // 编码格式，如 utf-8、gbk、gb2312 等
    private String charset;

    // 调用接口版本，固定为 1.0
    private String version;

    // 签名类型，目前支持 RSA2 和 RSA
    private String sign_type;

    // 签名
    private String sign;

    // 授权方的 APPID
    private String auth_app_id;

    // 支付宝交易号
    private String trade_no;

    // 支付宝分配给开发者的应用 ID
    private String app_id;

    // 商家订单号，原支付请求的商家订单号
    private String out_trade_no;

    // 商家业务号，通常是退款通知中返回的退款申请流水号
    private String out_biz_no;

    // 买家支付宝账号 ID，以 2088 开头的 16 位数字
    private String buyer_id;

    // 卖家支付宝账号 ID，以 2088 开头的 16 位数字
    private String seller_id;

    // 交易状态
    private String trade_status;

    // 订单金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal total_amount;

    // 实收金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal receipt_amount;

    // 开票金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal invoice_amount;

    // 用户在交易中支付的金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal buyer_pay_amount;

    // 使用集分宝支付的金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal point_amount;

    // 总退款金额，单位为人民币（元），精确到小数点后 2 位
    private BigDecimal refund_fee;

    // 订单标题/商品标题/交易标题/订单关键字等
    private String subject;

    // 商品描述，该订单的备注、描述、明细等
    private String body;

    // 交易创建时间，格式为 yyyy-MM-dd HH:mm:ss
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC+8")
    private Date gmt_create;

    // 交易付款时间，格式为 yyyy-MM-dd HH:mm:ss
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC+8")
    private Date gmt_payment;

    // 交易退款时间，格式为 yyyy-MM-dd HH:mm:ss.S
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC+8")
    private Date gmt_refund;

    // 交易结束时间，格式为 yyyy-MM-dd HH:mm:ss
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "UTC+8")
    private Date gmt_close;

    // 支付金额信息，支付成功的各个渠道金额信息
    private String fund_bill_list;
    // 优惠券信息，本交易支付时所使用的所有优惠券信息
    private String voucher_detail_list;

    // 回传参数，公共回传参数，如果请求时传递了该参数，则返回的异步通知会原样传回
    private String passback_params;

//    public Map<String, String> toMap() {
//
//        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
//        Map<String, String> paramMap = new HashMap<>();
//
//        paramMap.put("notify_time", notify_time != null ? notify_time.format(formatter) : null);
//        paramMap.put("notify_type", notify_type);
//        paramMap.put("notify_id", notify_id);
//        paramMap.put("charset", charset);
//        paramMap.put("version", version);
//        paramMap.put("sign_type", sign_type);
//        paramMap.put("auth_app_id", auth_app_id);
//        paramMap.put("trade_no", trade_no);
//        paramMap.put("app_id", app_id);
//        paramMap.put("out_trade_no", out_trade_no);
//        paramMap.put("out_biz_no", out_biz_no);
//        paramMap.put("buyer_id", buyer_id);
//        paramMap.put("seller_id", seller_id);
//        paramMap.put("trade_status", trade_status);
//        paramMap.put("total_amount", total_amount != null ? total_amount.toString() : null);
//        paramMap.put("receipt_amount", receipt_amount != null ? receipt_amount.toString() : null);
//        paramMap.put("invoice_amount", invoice_amount != null ? invoice_amount.toString() : null);
//        paramMap.put("buyer_pay_amount", buyer_pay_amount != null ? buyer_pay_amount.toString() : null);
//        paramMap.put("point_amount", point_amount != null ? point_amount.toString() : null);
//        paramMap.put("refund_fee", refund_fee != null ? refund_fee.toString() : null);
//        paramMap.put("subject", subject);
//        paramMap.put("body", body);
//        paramMap.put("gmt_create", gmt_create != null ? gmt_create.format(formatter) : null);
//        paramMap.put("gmt_payment", gmt_payment != null ? gmt_payment.format(formatter) : null);
//        paramMap.put("gmt_refund", gmt_refund != null ? gmt_refund.format(formatter) : null);
//        paramMap.put("gmt_close", gmt_close != null ? gmt_close.format(formatter) : null);
//        paramMap.put("fund_bill_list", fund_bill_list);
//        paramMap.put("voucher_detail_list", voucher_detail_list);
//        paramMap.put("passback_params", passback_params);
//
//        // 移除空值
//        paramMap.values().removeIf(Objects::isNull);
//
//        return paramMap;
//    }
}



