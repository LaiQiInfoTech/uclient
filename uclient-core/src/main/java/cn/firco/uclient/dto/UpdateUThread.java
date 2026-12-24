package cn.firco.uclient.dto;

import cn.firco.uclient.value.eunm.Status;
import cn.firco.uclient.value.eunm.UThreadAccessMode;
import jakarta.validation.constraints.Size;
import lombok.Data;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
@Data
public class UpdateUThread {
    @Size(max = 255)
    private String key;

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
