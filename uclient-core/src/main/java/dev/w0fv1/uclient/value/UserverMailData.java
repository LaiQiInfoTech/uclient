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
public class UserverMailData {
    private Long id;
    private String messageId;
    private Integer messageNumber;
    private String subject;
    private String fromAddress;
    private List<String> toAddresses;
    private String preview;
    private String body;
    private OffsetDateTime sentTime;
    private OffsetDateTime receivedTime;
    private Boolean seen;
}



