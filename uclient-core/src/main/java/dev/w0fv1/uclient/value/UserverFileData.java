package dev.w0fv1.uclient.value;

public record UserverFileData(
        Long id,
        String filename,
        String originalFilename,
        String mimeType,
        Long size,
        String url
) {
}
