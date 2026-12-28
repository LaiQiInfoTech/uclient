package cn.firco.uclient.value;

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
        OffsetDateTime updatedTime,
        OffsetDateTime lastUsedTime) {
    public UserverApiKey(String uuid, String name, String key, String keyPrefix, String ownerType,
                         String scopeWebsiteUuid, BigDecimal maxPoints, BigDecimal usedPoints, String status,
                         OffsetDateTime createdTime, Long administratorUserId) {
        this(uuid, name, key, keyPrefix, ownerType, scopeWebsiteUuid, maxPoints, usedPoints, status,
                createdTime, administratorUserId, null, null, null);
    }

    public UserverApiKey(String uuid, String name, String key, String keyPrefix, String ownerType,
                         String scopeWebsiteUuid, BigDecimal maxPoints, BigDecimal usedPoints, String status,
                         OffsetDateTime createdTime, Long administratorUserId, String externalKey,
                         OffsetDateTime updatedTime) {
        this(uuid, name, key, keyPrefix, ownerType, scopeWebsiteUuid, maxPoints, usedPoints, status,
                createdTime, administratorUserId, externalKey, updatedTime, null);
    }

    @Override
    public String toString() {
        return "UserverApiKey[uuid=" + uuid + ", ownerType=" + ownerType + "]";
    }
}
