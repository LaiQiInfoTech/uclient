package dev.w0fv1.uclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;

@Data
@ToString
@NoArgsConstructor
public class CreateRefund {
    private String paymentUuid;
    private BigDecimal refundAmount;
    private String refundReason;

    public CreateRefund(String paymentUuid, BigDecimal refundAmount, String refundReason) {
        this.paymentUuid = paymentUuid;
        this.refundAmount = refundAmount;
        this.refundReason = refundReason;
    }
}



