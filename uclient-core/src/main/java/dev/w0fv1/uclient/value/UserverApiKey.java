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
        Long administratorUserId,
        String externalKey,
        OffsetDateTime updatedTime) {
    public UserverApiKey(String uuid, String name, String key, String keyPrefix, String ownerType,
                         String scopeWebsiteUuid, BigDecimal maxPoints, BigDecimal usedPoints, String status,
                         OffsetDateTime createdTime, Long administratorUserId) {
        this(uuid, name, key, keyPrefix, ownerType, scopeWebsiteUuid, maxPoints, usedPoints, status,
                createdTime, administratorUserId, null, null);
    }

    @Override
    public String toString() {
        return "UserverApiKey[uuid=" + uuid + ", ownerType=" + ownerType + "]";
    }
}
