package dev.w0fv1.uclient.value;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@ToString

@NoArgsConstructor
@AllArgsConstructor
public class UserverUploadFileUrl {
    private Long id;
    private String filename;
    private String originalFilename;
    private Long size;
    private String uploadUrl;
    private String downloadUrl;

    public UserverUploadFileUrl(Long id, String filename, String uploadUrl, String downloadUrl) {
        this.id = id;
        this.filename = filename;
        this.originalFilename = filename;
        this.size = null;
        this.uploadUrl = uploadUrl;
        this.downloadUrl = downloadUrl;
    }

}



