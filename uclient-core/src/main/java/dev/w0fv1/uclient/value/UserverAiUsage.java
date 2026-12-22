package dev.w0fv1.uclient.value;

import java.math.BigDecimal;

public record UserverAiUsage(
        BigDecimal availableCredits,
        BigDecimal consumedCredits,
        long requestCount,
        long inputTokens,
        long outputTokens,
        long reasoningTokens,
        long cachedTokens) {
}
