package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.ipdeep.IpdeepCredential;
import dev.w0fv1.uclient.value.ipdeep.IpdeepOrderQuery;
import dev.w0fv1.uclient.value.ipdeep.IpdeepPurchaseReceipt;
import dev.w0fv1.uclient.value.ipdeep.IpdeepStaticOrder;
import dev.w0fv1.uclient.value.ipdeep.IpdeepStaticProxy;
import dev.w0fv1.uclient.value.ipdeep.IpdeepStaticPurchase;

public final class UserverIpdeepClient {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final UserverIpdeepOperation operation;

    public UserverIpdeepClient(UserverContext context, IpdeepCredential credential) {
        this.operation = new UserverIpdeepOperation(context, credential);
    }

    public Result<IpdeepStaticProxy.Page> get() {
        return get(1);
    }

    public Result<IpdeepStaticProxy.Page> get(int page) {
        return operation.list(new IpdeepStaticProxy.Query(page, DEFAULT_PAGE_SIZE, null, null));
    }

    public Result<IpdeepStaticProxy> get(Long instanceId) {
        return operation.detail(instanceId);
    }

    public Result<IpdeepStaticProxy.Page> list(IpdeepStaticProxy.Query query) {
        return operation.list(query);
    }

    public Result<IpdeepPurchaseReceipt> purchase(IpdeepStaticPurchase purchase) {
        return operation.purchase(purchase);
    }

    public Result<IpdeepStaticOrder> order(IpdeepOrderQuery query) {
        return operation.order(query);
    }
}
