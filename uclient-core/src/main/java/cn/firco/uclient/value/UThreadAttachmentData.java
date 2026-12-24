package cn.firco.uclient.value;

import lombok.Data;

@Data
public class UThreadAttachmentData {
    private Long id;
    private String filename;
    private String originalFilename;
    private String mimeType;
    private Long size;
    private String url;
}
