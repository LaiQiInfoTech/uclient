package dev.w0fv1.uclient.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
public class CreateHttpContentLog {
    @Size(max = 64)
    private String traceId;
    @NotBlank
    @Size(max = 16)
    private String method;
    @NotBlank
    @Size(max = 2048)
    private String path;
    @Size(max = 4096)
    private String query;
    @Size(max = 64)
    private String sourceIp;
    private Integer sourcePort;
    @Size(max = 256)
    private String targetHost;
    private Integer targetPort;
    @Size(max = 256)
    private String requestContentType;
    private String requestBody;
    private Long requestSize;
    @Size(max = 64)
    private String requestSha256;
    private Integer responseStatus;
    @Size(max = 256)
    private String responseContentType;
    private String responseBody;
    private Long responseSize;
    @Size(max = 64)
    private String responseSha256;
    private Long durationMillis;
    private OffsetDateTime occurredAt;
}
