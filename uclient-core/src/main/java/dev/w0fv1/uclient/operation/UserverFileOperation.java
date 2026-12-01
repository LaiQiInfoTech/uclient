package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.dto.DeleteFile;
import dev.w0fv1.uclient.dto.GenerateFileUploadUrl;
import dev.w0fv1.uclient.dto.UserverFileResolveRequest;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverFileUpload;
import dev.w0fv1.uclient.value.UserverUploadFileUrl;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.UserverFileData;

import java.util.List;

public class UserverFileOperation {
    private final UserverContext context;

    public UserverFileOperation(UserverContext context) {
        this.context = context;
    }

    public Result<UserverUploadFileUrl> generateFileUploadUrl(AccessAuth auth, UserverFileUpload upload) {
        return generateFileUploadUrl(auth.getAccessId(), upload);
    }

    public Result<UserverUploadFileUrl> generateFileUploadUrl(String accessId, UserverFileUpload upload) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().generateFileUploadUrl(
                credential.getId(),
                context.authHeaders(),
                new GenerateFileUploadUrl(accessId, upload.getMimeType(), upload.getOriginalFilename(), upload.getSize()))
                .requireData("获取文件上传URL");
    }

    public Result<UserverUploadFileUrl> generateWebsiteFileUploadUrl(UserverFileUpload upload) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().generateFileUploadUrl(
                credential.getId(),
                context.authHeaders(),
                new GenerateFileUploadUrl(null, upload.getMimeType(), upload.getOriginalFilename(), upload.getSize()))
                .requireData("获取文件上传URL");
    }

    public Result<List<UserverFileData>> resolveFiles(String accessId, List<Long> fileIds) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().resolveFiles(
                credential.getId(),
                context.authHeaders(),
                new UserverFileResolveRequest(accessId, fileIds))
                .requireData("读取文件");
    }

    public Result<Void> deleteWebsiteFile(Long fileId, String downloadUrl) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().deleteFile(
                credential.getId(),
                context.authHeaders(),
                new DeleteFile(fileId, downloadUrl))
                .toResult("删除文件");
    }
}
