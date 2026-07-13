package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserverFileUpload {
    private String mimeType;
    private String originalFilename;
    private Long size;

    public UserverFileUpload(String mimeType) {
        this.mimeType = mimeType;
    }

    public UserverFileUpload(String mimeType, String originalFilename) {
        this.mimeType = mimeType;
        this.originalFilename = originalFilename;
    }
}
