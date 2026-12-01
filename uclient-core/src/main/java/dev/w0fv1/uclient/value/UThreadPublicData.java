package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Status;
import dev.w0fv1.uclient.value.eunm.UThreadKind;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class UThreadPublicData {
    private UThreadKind kind;
    private String uuid;
    private String key;
    private String sectionUuid;
    private String sectionName;
    private String title;
    private String content;
    private List<UThreadAiteUserData> aiteList = List.of();
    private String authorAccessId;
    private String authorName;
    private String authorAvatar;
    private Long messageCount;
    private OffsetDateTime lastMessageTime;
    private Boolean pinned;
    private Boolean locked;
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
}
