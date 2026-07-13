package dev.w0fv1.uclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class GenerateFileUploadUrl {
    private String accessId;
    private String mimeType;
    private String originalFilename;
    private Long size;

    public GenerateFileUploadUrl(String accessId, String mimeType) {
        this.accessId = accessId;
        this.mimeType = mimeType;
    }

    public GenerateFileUploadUrl(String accessId, String mimeType, String originalFilename) {
        this.accessId = accessId;
        this.mimeType = mimeType;
        this.originalFilename = originalFilename;
    }

    public GenerateFileUploadUrl(String accessId, String mimeType, String originalFilename, Long size) {
        this.accessId = accessId;
        this.mimeType = mimeType;
        this.originalFilename = originalFilename;
        this.size = size;
    }
}



