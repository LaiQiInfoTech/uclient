package dev.w0fv1.uclient.value;

import java.time.Instant;

public record UThreadSubscription(String url, Instant expiresAt, long websiteId, String threadUuid,
                                  String userAccessId, String agentUuid, long cursor) {
    public UThreadSubscription(String url, Instant expiresAt, long websiteId, String threadUuid,
                               String userAccessId, String agentUuid) {
        this(url, expiresAt, websiteId, threadUuid, userAccessId, agentUuid, 0);
    }

    @Override
    public String toString() {
        return "UThreadSubscription[websiteId=" + websiteId + ", threadUuid=" + threadUuid + "]";
    }
}
