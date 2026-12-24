package cn.firco.uclient.dto;

import cn.firco.uclient.value.eunm.Status;
import cn.firco.uclient.value.eunm.UThreadSectionAccessMode;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateUThreadSection {
    @Size(max = 255)
    private String key;

    @Size(max = 128)
    private String name;

    private Integer sortOrder;

    private Status status;

    private UThreadSectionAccessMode accessMode;

    private List<Long> managerUserIds;

    private List<String> managerAccessIds;

    private List<String> managerUserUuids;

    private List<Long> knownUserIds;

    private List<String> knownAccessIds;

    private List<String> knownUserUuids;
}
