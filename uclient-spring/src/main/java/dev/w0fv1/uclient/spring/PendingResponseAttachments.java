package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.value.ResponseAttachment;

import java.util.List;

public record PendingResponseAttachments(List<ResponseAttachment> attachments) {
    public PendingResponseAttachments {
        if (attachments == null) {
            attachments = List.of();
        } else {
            attachments = List.copyOf(attachments);
        }
    }
}
