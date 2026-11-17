package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserverMailMessageData {
    private Long id;
    private String uuid;
    private Long websiteId;
    private Long mailboxId;
    private String mailboxAddress;
    private String subject;
    private String from;
    private List<String> to;
    private String preview;
    private String content;
    private OffsetDateTime receivedTime;
    private Boolean seen;
    private boolean truncated;
}
