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
    @Size(max = 256)
    private String paymentUuid;

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal refundAmount;

    @Size(max = 1024)
    private String refundReason;

    public CreateRefund(String paymentUuid, BigDecimal refundAmount, String refundReason) {
        this.paymentUuid = paymentUuid;
        this.refundAmount = refundAmount;
        this.refundReason = refundReason;
    }
}



