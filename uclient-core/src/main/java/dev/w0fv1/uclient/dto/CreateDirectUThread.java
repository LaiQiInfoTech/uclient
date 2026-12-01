package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateDirectUThread {
    @Size(max = 255)
    private String key;

    @NotBlank
    @Size(max = 256)
    private String title;

    @NotBlank
    private String content;

    @NotBlank
    @Size(max = 256)
    private String creatorAccessId;

    @Size(min = 2, max = 2)
    private List<@NotBlank @Size(max = 256) String> memberAccessIds = List.of();

    @NotBlank
    @Size(max = 256)
    private String idempotencyKey;
}
