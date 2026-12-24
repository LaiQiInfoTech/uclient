package cn.firco.uclient.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DeleteFile {
    private Long fileId;
    private String downloadUrl;

    public DeleteFile(Long fileId, String downloadUrl) {
        this.fileId = fileId;
        this.downloadUrl = downloadUrl;
    }
}
