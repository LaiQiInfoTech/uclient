package cn.firco.uclient.value;

public record UploadedFile(
        Long fileId,
        String storageName,
        String originalFilename,
        String mimeType,
        long size,
        String downloadUrl
) {
}
