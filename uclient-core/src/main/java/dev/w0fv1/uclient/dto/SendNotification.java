package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SendNotification(
        @NotBlank @Size(max = 64) String channel,
        @NotBlank @Size(max = 256) String accessId,
        @NotBlank @Size(max = 255) String eventId,
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 2000) String body,
        @Size(max = 1000) String url,
        @Size(max = 255) String coalescingKey,
        @Size(max = 256) String senderAccessId,
        @Size(max = 256) String thread) {
    public SendNotification(String channel, String accessId, String eventId, String title, String body, String url, String coalescingKey, String senderAccessId) {
        this(channel, accessId, eventId, title, body, url, coalescingKey, senderAccessId, null);
    }

    public SendNotification withThread(String thread) {
        return new SendNotification(channel, accessId, eventId, title, body, url, coalescingKey, senderAccessId, thread);
    }

    public SendNotification(String channel, String accessId, String eventId, String title, String body, String url, String coalescingKey) {
        this(channel, accessId, eventId, title, body, url, coalescingKey, null);
    }

    public SendNotification(String channel, String accessId, String eventId, String title, String body, String url) {
        this(channel, accessId, eventId, title, body, url, null, null);
    }
}
