package dev.w0fv1.uclient.value;

import java.time.OffsetDateTime;

public record UThreadEvent(long cursor, String type, String threadUuid, String messageUuid,
                           String actorAccessId, String actorAgentUuid, OffsetDateTime createdTime) {
}
