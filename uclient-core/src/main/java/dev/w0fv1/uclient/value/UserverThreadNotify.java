package dev.w0fv1.uclient.value;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserverThreadNotify {
    private Integer version = 1;
    private String event;
    private Long websiteId;
    private String threadUuid;
    private String sectionUuid;
    private String messageUuid;
    private String authorAccessId;
    private OffsetDateTime createdTime;
}
