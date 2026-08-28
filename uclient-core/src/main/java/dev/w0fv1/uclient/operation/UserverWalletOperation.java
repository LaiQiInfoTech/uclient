package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateWebsiteUserTransferRequest;
import dev.w0fv1.uclient.dto.CreateWebsiteCashout;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWallet;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import dev.w0fv1.uclient.value.UserverWalletTransactionPage;
import dev.w0fv1.uclient.value.UserverCashout;
import dev.w0fv1.uclient.value.UserverCashoutPage;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

public class UserverWalletOperation {
    private final UserverContext context;

    public UserverWalletOperation(UserverContext context) {
        this.context = context;
    }

    public Result<UserverWallet> get() {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().getWebsiteWallet(
                credential.getId(), context.authHeaders()).requireData("查询站点钱包");
    }

    public Result<UserverWalletTransactionPage> listTransactions(Long offset, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        long normalizedOffset = 0;
        if (offset != null) {
            normalizedOffset = offset;
        }
        int normalizedSize = 20;
        if (size != null) {
            normalizedSize = size;
        }
        return context.userverApiClient().listWebsiteWalletTransactions(
                credential.getId(), context.authHeaders(), normalizedOffset, normalizedSize).requireData("查询站点U点流水");
    }

    public Result<UserverWalletTransferRequest> createUserTransferRequest(CreateWebsiteUserTransferRequest request) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().createWebsiteUserTransferRequest(
                credential.getId(), context.authHeaders(), request).requireData("创建用户转账请求");
    }

    public Result<UserverWalletTransferRequest> transferUserRequestIfSufficient(String requestUuid) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().transferWebsiteUserRequestIfSufficient(
                credential.getId(), context.authHeaders(), requestUuid).requireData("执行用户转账请求");
    }

    public Result<UserverCashout> createCashout(CreateWebsiteCashout request) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().createWebsiteCashout(
                credential.getId(), context.authHeaders(), request).requireData("发起站点提现");
    }

    public Result<UserverCashoutPage> listCashouts(Long offset, Integer size) {
        UserverWebsiteCredential credential = context.websiteCredential();
        long normalizedOffset = 0;
        if (offset != null) {
            normalizedOffset = offset;
        }
        int normalizedSize = 20;
        if (size != null) {
            normalizedSize = size;
        }
        return context.userverApiClient().listWebsiteCashouts(
                credential.getId(), context.authHeaders(), normalizedOffset, normalizedSize).requireData("查询站点提现");
    }
}
