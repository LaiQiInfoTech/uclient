package dev.w0fv1.uclient.dto;

import dev.w0fv1.uclient.value.eunm.UserReceiveType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateWebsiteCashout {
    @NotNull
    @DecimalMin("1.00")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal amount;

    @NotNull
    private UserReceiveType receiveType;

    @Size(max = 1024)
    private String remark;
}
