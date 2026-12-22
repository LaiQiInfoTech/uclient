package dev.w0fv1.uclient.value;

import java.math.BigDecimal;

public record AiGeneration(String id, String model, AiCapability type, String status, Object output, Usage usage) {
    public record Usage(BigDecimal credits) {
    }
}
