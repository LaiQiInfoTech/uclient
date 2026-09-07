package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString
@NoArgsConstructor
public class CreateRefund {
    @jakarta.validation.constraints.NotBlank
    @Size(max = 256)
    private String requestId;
    private boolean manual;
    @Size(max = 256)
    private String paymentUuid;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal refundAmount;

    @Size(max = 1024)
    private String refundReason;

    public CreateRefund(String paymentUuid, BigDecimal refundAmount, String refundReason) {
        this(paymentUuid, refundAmount, refundReason, java.util.UUID.randomUUID().toString());
    }

    public CreateRefund(String paymentUuid, BigDecimal refundAmount, String refundReason, String requestId) {
        this.requestId = requestId;
        this.paymentUuid = paymentUuid;
        this.refundAmount = refundAmount;
        this.refundReason = refundReason;
    }
}



