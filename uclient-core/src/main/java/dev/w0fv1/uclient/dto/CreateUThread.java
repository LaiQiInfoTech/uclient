package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateUThread {
    @NotBlank
    @Size(max = 256)
    private String title;

    @NotBlank
    private String content;

    @Size(max = 256)
    private String sectionUuid;

    @Size(max = 256)
    private String accessId;

    private List<Long> aiteUserIds = List.of();

    private List<String> aiteAccessIds = List.of();

    private List<String> aiteUserUuids = List.of();
}
