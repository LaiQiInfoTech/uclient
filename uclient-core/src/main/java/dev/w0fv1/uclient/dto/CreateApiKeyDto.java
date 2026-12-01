package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreateApiKeyDto(
        @Size(max = 128) String name,
        @PositiveOrZero @Digits(integer = 18, fraction = 12) BigDecimal maxPoints,
        @Size(max = 255) String externalKey) {
    public CreateApiKeyDto(String name, BigDecimal maxPoints) {
        this(name, maxPoints, null);
    }
}
