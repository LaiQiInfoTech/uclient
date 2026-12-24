package cn.firco.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import jakarta.validation.constraints.NotNull;
import cn.firco.uclient.value.eunm.UThreadAttachmentAccess;

import java.util.List;

@Data
public class CreateUThread {
    @Size(max = 255)
    private String key;

    @NotNull
    private cn.firco.uclient.value.eunm.Status status = cn.firco.uclient.value.eunm.Status.HIDDEN;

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
