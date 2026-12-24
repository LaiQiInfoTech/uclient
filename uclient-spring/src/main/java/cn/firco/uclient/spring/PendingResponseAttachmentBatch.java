package cn.firco.uclient.spring;

import cn.firco.uclient.value.ResponseAttachment;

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
