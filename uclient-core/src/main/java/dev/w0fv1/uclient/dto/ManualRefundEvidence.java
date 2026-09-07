package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;

public record ManualRefundEvidence(
        @NotNull Channel channel,
        @NotBlank @Size(max = 256) String transactionId,
        @NotBlank @Size(max = 256) String recipient,
        @NotBlank @Size(max = 256) String fundingAccount,
        @NotBlank @Size(max = 2048) String evidence,
        @NotNull OffsetDateTime paidAt,
        @NotBlank @Size(max = 256) String operator
) {
    public enum Channel { WECHAT, ALIPAY, BANK_TRANSFER, CASH, OTHER }

    public ManualRefundEvidence {
        if (channel == null || transactionId == null || transactionId.isBlank()
                || recipient == null || recipient.isBlank() || fundingAccount == null || fundingAccount.isBlank()
                || evidence == null || evidence.isBlank() || paidAt == null || operator == null || operator.isBlank()) {
            throw new IllegalArgumentException("人工退款凭证不完整");
        }
        if (paidAt.isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("实际退款时间不能晚于当前时间");
        }
    }
}
