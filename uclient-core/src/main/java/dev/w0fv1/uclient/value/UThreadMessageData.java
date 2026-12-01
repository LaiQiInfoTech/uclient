package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Status;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class UThreadMessageData {
    private Long id;
    private String uuid;
    private String key;
    private Long websiteId;
    private String threadUuid;
    private String content;
    private String agentUuid;
    private List<UThreadAttachmentData> files = List.of();
    private List<UThreadAttachmentData> images = List.of();
    private List<UThreadAiteUserData> aiteList = List.of();
    private String authorAccessId;
    private String authorName;
    private String authorAvatar;
    private long likeCount;
    private boolean likedByViewer;
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
}
