package dev.w0fv1.uclient.operation;

import java.io.File;
import java.io.IOException;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

final class FileSaver {
    private final OkHttpClient httpClient;

    FileSaver(OkHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    void s3SaveFile(File file, String uploadUrl, String mimeType) {
        put(uploadUrl, RequestBody.create(file, mediaType(mimeType)));
    }

    void s3SaveFile(byte[] content, String uploadUrl, String mimeType) {
        put(uploadUrl, RequestBody.create(content, mediaType(mimeType)));
    }

    private void put(String uploadUrl, RequestBody content) {
        Request request = new Request.Builder().url(uploadUrl).put(content).build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IllegalStateException("S3 upload failed: " + response.code() + " - " + response.message());
            }
        } catch (IOException exception) {
            throw new IllegalStateException("S3 upload process encountered an IO error", exception);
        }
    }

    private static MediaType mediaType(String mimeType) {
        return MediaType.parse(mimeType == null || mimeType.isBlank() ? "application/octet-stream" : mimeType);
    }
}
