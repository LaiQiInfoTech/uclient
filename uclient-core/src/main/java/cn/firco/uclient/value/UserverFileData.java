package cn.firco.uclient.value;

public record UserverFileData(
        Long id,
        String filename,
        String originalFilename,
        String mimeType,
        Long size,
        String url
) {
}
