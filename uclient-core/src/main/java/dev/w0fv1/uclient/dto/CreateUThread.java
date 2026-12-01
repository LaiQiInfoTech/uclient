package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import dev.w0fv1.uclient.value.eunm.UThreadAttachmentAccess;

import java.util.List;

@Data
public class CreateUThread {
    @Size(max = 255)
    private String key;

    @NotNull
    private dev.w0fv1.uclient.value.eunm.Status status = dev.w0fv1.uclient.value.eunm.Status.HIDDEN;

    @NotNull
    private UThreadAttachmentAccess attachmentAccess = UThreadAttachmentAccess.THREAD;

    @NotBlank
    @Size(max = 256)
    private String title;

    @NotBlank
    private String content;

    @Size(max = 256)
    private String sectionUuid;

    @Size(max = 256)
    private String accessId;

    @Size(max = 256)
    private String idempotencyKey;

    private List<Long> aiteUserIds = List.of();

    private List<String> aiteAccessIds = List.of();

    private List<String> aiteUserUuids = List.of();
}
