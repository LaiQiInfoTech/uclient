package dev.w0fv1.uclient.dto;

import dev.w0fv1.uclient.value.eunm.Status;
import dev.w0fv1.uclient.value.eunm.UThreadAccessMode;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UpdateUThread {
    @Size(max = 256)
    private String title;

    private String content;

    @Size(max = 256)
    private String sectionUuid;

    private Boolean clearSection;

    private Boolean pinned;

    private Boolean locked;

    private UThreadAccessMode accessMode;

    private String allowedAccessIds;

    private Status status;
}
