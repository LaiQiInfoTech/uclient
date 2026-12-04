package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.UploadFileData;
import dev.w0fv1.uclient.value.UploadedFile;
import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverFileUpload;
import dev.w0fv1.uclient.value.UserverUploadFileUrl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverFileUploaderTest {

    @Test
    void uploadsUsingProcessedFileMetadata() {
        Userver userver = mock(Userver.class);
        FileSaver fileSaver = mock(FileSaver.class);
        UserverUploadFileUrl url = new UserverUploadFileUrl(
                42L,
                "stored.webp",
                "logo.webp",
                4L,
                "https://upload.example/logo.webp",
                "https://cdn.example/logo.webp"
        );
        when(userver.generateWebsiteFileUploadUrl(any())).thenReturn(Result.success(url));
        UserverFileUploader uploader = new UserverFileUploader(() -> userver, fileSaver);
        UploadFileData file = new UploadFileData(new byte[]{1, 2, 3, 4}, "image/webp", "logo.webp");

        UploadedFile result = uploader.upload(file);

        assertEquals("https://cdn.example/logo.webp", result.downloadUrl());
        assertEquals(42L, result.fileId());
        assertEquals("logo.webp", result.originalFilename());
        ArgumentCaptor<UserverFileUpload> metadata = ArgumentCaptor.forClass(UserverFileUpload.class);
        verify(userver).generateWebsiteFileUploadUrl(metadata.capture());
        assertEquals("image/webp", metadata.getValue().getMimeType());
        assertEquals("logo.webp", metadata.getValue().getOriginalFilename());
        assertEquals(4L, metadata.getValue().getSize());
        verify(fileSaver).s3SaveFile(file.content(), "https://upload.example/logo.webp", "image/webp");
    }

    @Test
    void removesFileRecordWhenObjectUploadFails() {
        Userver userver = mock(Userver.class);
        FileSaver fileSaver = mock(FileSaver.class);
        UserverUploadFileUrl url = new UserverUploadFileUrl(
                42L,
                "stored.webp",
                "logo.webp",
                3L,
                "https://upload.example/logo.webp",
                "https://cdn.example/logo.webp"
        );
        when(userver.generateWebsiteFileUploadUrl(any())).thenReturn(Result.success(url));
        when(userver.deleteWebsiteFile(42L, "https://cdn.example/logo.webp")).thenReturn(Result.success());
        doThrow(new IllegalStateException("put failed"))
                .when(fileSaver)
                .s3SaveFile(any(byte[].class), any(), any());
        UserverFileUploader uploader = new UserverFileUploader(() -> userver, fileSaver);

        assertThrows(IllegalStateException.class, () -> uploader.upload(
                new UploadFileData(new byte[]{1, 2, 3}, "image/webp", "logo.webp")
        ));

        verify(userver).deleteWebsiteFile(42L, "https://cdn.example/logo.webp");
    }
}
