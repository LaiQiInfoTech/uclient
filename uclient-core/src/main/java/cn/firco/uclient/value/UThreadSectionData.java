package cn.firco.uclient.value;

import cn.firco.uclient.value.eunm.Status;
import cn.firco.uclient.value.eunm.UThreadSectionAccessMode;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class UThreadSectionData {
    private Long id;
    private String uuid;
    private String key;
    private Long websiteId;
    private String name;
    private Integer sortOrder;
    private UThreadSectionAccessMode accessMode;
    private List<UThreadAiteUserData> managerList = List.of();
    private List<UThreadAiteUserData> knownList = List.of();
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
}
