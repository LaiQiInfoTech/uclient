package cn.firco.uclient.value;

import cn.firco.uclient.value.eunm.Status;
import cn.firco.uclient.value.eunm.UThreadAccessMode;
import cn.firco.uclient.value.eunm.UThreadKind;
import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class UThreadData {
    private Long id;
    private String uuid;
    private String key;
    private Long websiteId;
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
    private UThreadKind kind;
    private List<String> memberAccessIds = List.of();
    private UThreadAccessMode accessMode;
    private String allowedAccessIds;
    private Status status;
    private OffsetDateTime createdTime;
    private OffsetDateTime updatedTime;
}
