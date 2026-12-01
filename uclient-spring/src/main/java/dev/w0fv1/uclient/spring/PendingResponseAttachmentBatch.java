package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.value.ResponseAttachment;

import java.util.List;

public record PendingResponseAttachmentBatch(List<ResponseAttachment> attachments) {
    public PendingResponseAttachmentBatch {
        if (attachments == null) {
            attachments = List.of();
        } else {
            attachments = List.copyOf(attachments);
        }
    }
}
