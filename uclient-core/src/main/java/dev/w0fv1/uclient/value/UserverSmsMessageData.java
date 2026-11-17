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
public class UserverSmsMessageData {
    private Long id;
    private String uuid;
    private Long websiteId;
    private Long phoneId;
    private String receiverPhone;
    private String senderPhone;
    private String content;
    private String usageType;
    private OffsetDateTime createdTime;
}
