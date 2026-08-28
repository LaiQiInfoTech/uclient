package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateWebsiteUserTransferRequest {
    @NotBlank
    @Size(max = 256)
    private String userAccessId;

    @NotNull
    @DecimalMin(value = "0.01")
    @Digits(integer = 17, fraction = 2)
    private BigDecimal amount;

    @NotBlank
    @Size(max = 256)
    private String requestId;

    @NotBlank
    @Size(max = 256)
    private String title;

    @Size(max = 1024)
    private String description;
}
