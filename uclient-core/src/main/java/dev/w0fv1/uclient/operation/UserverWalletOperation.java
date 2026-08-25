package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.TransferWebsiteWallet;
import dev.w0fv1.uclient.dto.CreateWebsiteCashout;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWallet;
import dev.w0fv1.uclient.value.UserverWalletTransaction;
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
                credential.getId(), context.authHeaders(), normalizedOffset, normalizedSize).requireData("查询站点资金流水");
    }

    public Result<UserverWalletTransaction> transfer(TransferWebsiteWallet request) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().transferWebsiteWallet(
                credential.getId(), context.authHeaders(), request).requireData("发放站点返佣");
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
