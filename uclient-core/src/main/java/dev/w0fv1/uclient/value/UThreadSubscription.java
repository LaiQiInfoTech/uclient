package dev.w0fv1.uclient.value;

import java.time.Instant;

public record UThreadSubscription(String url, Instant expiresAt, long websiteId, String threadUuid,
                                  String userAccessId, String agentUuid) {
    @Override
    public String toString() {
        return "UThreadSubscription[websiteId=" + websiteId + ", threadUuid=" + threadUuid + "]";
    }
}
