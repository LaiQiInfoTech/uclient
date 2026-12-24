package cn.firco.uclient.value;

import lombok.Data;

import java.time.OffsetDateTime;
import java.util.List;

@Data
public class UThreadInboxData {
    private String threadUuid;
    private String title;
    private List<String> memberAccessIds = List.of();
    private String lastMessagePreview;
    private String lastMessageAuthorAccessId;
    private OffsetDateTime lastMessageTime;
    private long unreadCount;
    private boolean locked;
}
