package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.ResponseAttachmentType;

import java.util.Objects;

public record ResponseAttachment(ResponseAttachmentType type, String value) {
    public ResponseAttachment {
        Objects.requireNonNull(type, "type is required");
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("value is required");
        }
    }

    public static ResponseAttachment accessToken(String token) {
        return new ResponseAttachment(ResponseAttachmentType.ACCESS_TOKEN, token);
    }

    public static ResponseAttachment event(String event) {
        return new ResponseAttachment(ResponseAttachmentType.EVENT, event);
    }

    @Override
    public String toString() {
        return "ResponseAttachment[type=" + type + "]";
    }
}
