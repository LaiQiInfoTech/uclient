package cn.firco.uclient;

import cn.firco.uclient.dto.ManualRefundEvidence;
import cn.firco.uclient.operation.UserverPaymentOperation;
import cn.firco.uclient.value.UserverRefund;

public final class Urefund {
    private final UserverPaymentOperation operations;
    private final String requestId;

    Urefund(UserverPaymentOperation operations, String requestId) {
        if (requestId == null || requestId.isBlank()) throw new IllegalArgumentException("Invalid requestId");
        this.operations = operations;
        this.requestId = requestId;
    }

    public String requestId() {
        return requestId;
    }

    public UserverRefund details() {
        return operations.getRefund(requestId).orThrow(UserverException::new);
    }

    public UserverRefund completeManually(ManualRefundEvidence evidence) {
        return operations.manualRefund(requestId, evidence).orThrow(UserverException::new);
    }
}
