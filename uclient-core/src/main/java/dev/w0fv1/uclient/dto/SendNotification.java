package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendNotification(
        @NotBlank @Size(max = 256) String accessId,
        @NotBlank @Size(max = 255) String eventId,
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 2000) String body,
        @NotBlank @Size(max = 1000) String path,
        @Size(max = 255) String coalescingKey,
        @Size(max = 256) String senderAccessId,
        @Size(max = 256) String threadUuid) {
    public SendNotification(String accessId, String eventId, String title, String body, String path, String coalescingKey, String senderAccessId) {
        this(accessId, eventId, title, body, path, coalescingKey, senderAccessId, null);
    }

    public SendNotification withThread(String uuid) {
        return new SendNotification(accessId, eventId, title, body, path, coalescingKey, senderAccessId, uuid);
    }
    public SendNotification(String accessId, String eventId, String title, String body, String path, String coalescingKey) {
        this(accessId, eventId, title, body, path, coalescingKey, null);
    }

    public SendNotification(String accessId, String eventId, String title, String body, String path) {
        this(accessId, eventId, title, body, path, null, null);
    }
}
