package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import dev.w0fv1.uclient.value.eunm.UThreadSectionAccessMode;

import java.util.List;

@Data
public class CreateUThreadSection {
    @Size(max = 255)
    private String key;

    @NotBlank
    @Size(max = 128)
    private String name;

    private Integer sortOrder;

    private UThreadSectionAccessMode accessMode;

    private List<Long> managerUserIds = List.of();

    private List<String> managerAccessIds = List.of();

    private List<String> managerUserUuids = List.of();

    private List<Long> knownUserIds = List.of();

    private List<String> knownAccessIds = List.of();

    private List<String> knownUserUuids = List.of();
}
