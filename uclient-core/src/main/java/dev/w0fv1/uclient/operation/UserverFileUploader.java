package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.UploadFileData;

import dev.w0fv1.uclient.value.UploadedFile;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverFileUpload;
import dev.w0fv1.uclient.value.UserverUploadFileUrl;
import okhttp3.OkHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.function.Supplier;

public class UserverFileUploader {
    private static final Logger log = LoggerFactory.getLogger(UserverFileUploader.class);
    private final Supplier<Userver> userver;
    private final FileSaver fileSaver;

    public UserverFileUploader(Userver userver) {
        this(() -> userver);
    }

    public UserverFileUploader(Supplier<Userver> userver) {
        this(userver, new FileSaver(new OkHttpClient()));
    }

    public static UserverFileUploader fromResult(Supplier<Result<Userver>> connection) {
        return new UserverFileUploader(() -> {
            Result<Userver> resolved = connection.get();
            if (resolved.isFailed()) {
                throw new IllegalStateException(resolved.getMessage(), resolved.getCause());
            }
            return resolved.getData();
        });
    }

    UserverFileUploader(Supplier<Userver> userver, FileSaver fileSaver) {
        this.userver = userver;
        this.fileSaver = fileSaver;
    }

    public UploadedFile upload(UploadFileData file) {
        byte[] content = file.content();
        Userver connection = userver.get();
        UserverUploadFileUrl url = requestUpload(connection, file.mimeType(), file.fileName(), content.length);
        try {
            fileSaver.s3SaveFile(content, url.getUploadUrl(), file.mimeType());
            return uploadedFile(url, file.mimeType(), content.length);
        } catch (RuntimeException uploadException) {
            cleanup(connection, url);
            throw uploadException;
        }
    }

    public UploadedFile upload(Path path, String mimeType, String originalFilename, long size) {
        Userver connection = userver.get();
        UserverUploadFileUrl url = requestUpload(connection, mimeType, originalFilename, size);
        try {
            fileSaver.s3SaveFile(path.toFile(), url.getUploadUrl(), mimeType);
            return uploadedFile(url, mimeType, size);
        } catch (RuntimeException uploadException) {
            cleanup(connection, url);
            throw uploadException;
        }
    }

    public void delete(UploadedFile file) {
        Result<Void> result = userver.get().deleteWebsiteFile(file.fileId(), file.downloadUrl());
        if (result == null || result.isFailed()) {
            throw new IllegalStateException(result == null ? "删除文件失败" : result.getMessage());
        }
    }

    public UserverUploadFileUrl requestUpload(String mimeType, String originalFilename, long size) {
        return requestUpload(userver.get(), mimeType, originalFilename, size);
    }

    private UserverUploadFileUrl requestUpload(Userver connection, String mimeType, String originalFilename, long size) {
        UserverFileUpload metadata = new UserverFileUpload(
                mimeType,
                originalFilename,
                size
        );
        Result<UserverUploadFileUrl> result = connection.generateWebsiteFileUploadUrl(metadata);
        if (result.isFailed() || result.getData() == null) {
            throw new IllegalStateException("获取上传文件链接失败：" + result.getMessage());
        }
        return result.getData();
    }

    private UploadedFile uploadedFile(UserverUploadFileUrl url, String mimeType, long size) {
        return new UploadedFile(
                url.getId(),
                url.getFilename(),
                url.getOriginalFilename(),
                mimeType,
                size,
                url.getDownloadUrl()
        );
    }

    private void cleanup(Userver connection, UserverUploadFileUrl url) {
        try {
            Result<Void> deleteResult = connection.deleteWebsiteFile(url.getId(), url.getDownloadUrl());
            if (deleteResult.isFailed()) {
                log.warn("上传失败后的文件记录清理失败：{}", deleteResult.getMessage());
            }
        } catch (RuntimeException deleteException) {
            log.warn("上传失败后的文件记录清理异常", deleteException);
        }
    }
}
