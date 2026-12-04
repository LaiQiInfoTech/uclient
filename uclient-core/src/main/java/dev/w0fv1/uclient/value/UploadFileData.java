package dev.w0fv1.uclient.value;

import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

public record UploadFileData(byte[] content, String mimeType, String fileName) {

    public UploadFileData {
        Objects.requireNonNull(content, "文件内容不能为空");
        if (content.length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }
        content = content.clone();

        mimeType = StringUtils.trimToNull(mimeType);
        if (mimeType == null) {
            mimeType = "application/octet-stream";
        }

        fileName = StringUtils.trimToNull(fileName);
        if (fileName == null) {
            throw new IllegalArgumentException("文件名不能为空");
        }
    }
}
