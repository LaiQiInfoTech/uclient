package dev.w0fv1.uclient.value;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UserverApiKey(
        String uuid,
        String name,
        String key,
        String keyPrefix,
        String ownerType,
        String scopeWebsiteUuid,
        BigDecimal maxPoints,
        BigDecimal usedPoints,
        String status,
        OffsetDateTime createdTime,
        Long administratorUserId) {
    @Override
    public String toString() {
        return "UserverApiKey[uuid=" + uuid + ", ownerType=" + ownerType + "]";
    }
}
