package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverPaymentOperation;
import dev.w0fv1.uclient.value.UserverWebsitePayment;

public final class Upayment {
    private final UserverPaymentOperation operations;
    private final String uuid;

    Upayment(UserverPaymentOperation operations, String uuid) {
        if (uuid == null || uuid.isBlank()) throw new IllegalArgumentException("Invalid uuid");
        this.operations = operations;
        this.uuid = uuid;
    }

    public String uuid() {
        return uuid;
    }

    public UserverWebsitePayment details() {
        return operations.getPaymentResult(uuid).orThrow(UserverException::new);
    }

    public UserverWebsitePayment cancel() {
        return operations.cancelPayment(uuid).orThrow(UserverException::new);
    }

    public String payUrl() {
        return operations.buildPayUrl(uuid);
    }
}
