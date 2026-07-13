package dev.w0fv1.uclient.dto;

import lombok.Data;

import java.util.List;

@Data
public class CreateUThreadMessage {
    private String content;

    private String accessId;

    private List<Long> fileIds = List.of();

    private List<Long> imageIds = List.of();

    private List<Long> aiteUserIds = List.of();
}
