package cn.firco.uclient.dto;

import cn.firco.uclient.validation.NotificationChannelKey;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class CreateUThreadMessage {
    @Size(max = 255)
    private String key;

    private String content;

    private String accessId;
    private String agentUuid;
    @jakarta.validation.constraints.Size(max = 256)
    private String idempotencyKey;

    @NotificationChannelKey
    private String notificationChannel;

    private List<Long> fileIds = List.of();

    private List<Long> imageIds = List.of();

    private List<Long> aiteUserIds = List.of();
}
