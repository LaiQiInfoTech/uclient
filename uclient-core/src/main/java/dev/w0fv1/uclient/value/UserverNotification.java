package dev.w0fv1.uclient.value;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UserverNotification(UUID id, String recipient, String eventId, String title, String body,
                                  @Nullable String path, OffsetDateTime createdTime, @Nullable OffsetDateTime readTime, @Nullable String senderAccessId, String channel) {
}
