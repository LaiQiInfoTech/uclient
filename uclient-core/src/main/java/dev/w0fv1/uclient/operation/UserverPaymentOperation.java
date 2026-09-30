package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreatePayment;
import dev.w0fv1.uclient.dto.CreateRefund;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.UserverWebsitePayment;

public class UserverPaymentOperation {
    private final UserverContext context;

    public UserverPaymentOperation(UserverContext context) {
        this.context = context;
    }

    public Result<UserverWebsitePayment> createPayment(CreatePayment createPayment) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().createPayment(
                credential.getId(), context.authHeaders(), createPayment).requireData("创建支付单");
    }

    public Result<UserverWebsitePayment> cancelPayment(String paymentUuid) {
        return context.userverApiClient().cancelPayment(context.websiteCredential().getId(), context.authHeaders(), paymentUuid)
                .requireData("取消支付单");
    }

    public Result<UserverWebsitePayment> getPaymentResult(String paymentUuid) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().getPaymentResult(
                credential.getId(), context.authHeaders(), paymentUuid).requireData("查询支付单");
    }

    public Result<dev.w0fv1.uclient.value.UserverRefund> refundPayment(CreateRefund createRefund) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (createRefund == null || createRefund.getPaymentUuid() == null || createRefund.getPaymentUuid().isBlank()) {
            return Result.fail("退款支付单不能为空");
        }
        return context.userverApiClient().refundPayment(
                credential.getId(), context.authHeaders(), createRefund.getPaymentUuid(), createRefund).requireData("申请退款");
    }

    public Result<dev.w0fv1.uclient.value.UserverRefund> getRefund(String requestId) {
        return context.userverApiClient().getRefund(context.websiteCredential().getId(), context.authHeaders(), requestId).requireData("查询退款");
    }

    public Result<dev.w0fv1.uclient.value.UserverRefund> manualRefund(String requestId, dev.w0fv1.uclient.dto.ManualRefundEvidence evidence) {
        return context.userverApiClient().manualRefund(context.websiteCredential().getId(), context.authHeaders(), requestId, evidence).requireData("登记人工退款");
    }

    public Result<UserverWebsitePayment> createSystemPayment(CreatePayment createPayment) {
        createPayment.setUserAccessId(null);
        return createPayment(createPayment);
    }

    public String buildPayUrl(String paymentUuid) {
        return context.userverConfig().getHost() + "/payment/" + paymentUuid;
    }
}
