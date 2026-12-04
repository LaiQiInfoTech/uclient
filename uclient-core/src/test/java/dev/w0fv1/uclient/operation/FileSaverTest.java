package dev.w0fv1.uclient.operation;


import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FileSaverTest {

    @Test
    void uploadsBytesWithDeclaredMimeType() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setResponseCode(200));
            FileSaver fileSaver = new FileSaver(new OkHttpClient());
            byte[] content = "webp-content".getBytes(StandardCharsets.UTF_8);

            fileSaver.s3SaveFile(content, server.url("/logo.webp").toString(), "image/webp");

            RecordedRequest request = server.takeRequest();
            assertEquals("PUT", request.getMethod());
            assertEquals("image/webp", request.getHeaders().get("Content-Type"));
            assertArrayEquals(content, request.getBody().readByteArray());
        }
    }
}
