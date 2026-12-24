package cn.firco.uclient.value;

import cn.firco.uclient.value.eunm.RefundStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UserverRefund(
        String uuid,
        String paymentUuid,
        String requestId,
        BigDecimal amount,
        RefundStatus status,
        OffsetDateTime completedTime,
        String failureCode,
        String failureMessage,
        long revision,
        String key,
        OffsetDateTime createdTime,
        OffsetDateTime updatedTime
) {
    public UserverRefund(String uuid, String paymentUuid, String requestId, BigDecimal amount,
                         RefundStatus status, OffsetDateTime completedTime, String failureCode,
                         String failureMessage, long revision) {
        this(uuid, paymentUuid, requestId, amount, status, completedTime, failureCode, failureMessage,
                revision, null, null, null);
    }
}
