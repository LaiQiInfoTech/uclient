import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { failure, requireData, success } from "../result.js";
import type { UserverFileData, UserverFileUpload, UserverUploadFileUrl } from "../types/file.js";

export interface FileUploadOptions extends UserverFileUpload {
  accessId?: string | null;
  signal?: AbortSignal;
}

export class FileResource {
  constructor(private readonly http: HttpClient) {}

  generateUploadUrl(accessId: string | null, upload: UserverFileUpload): Promise<Result<UserverUploadFileUrl>> {
    return this.http
      .apiw<UserverUploadFileUrl>("POST", "/file/upload-url", {
        body: {
          accessId: accessId ?? null,
          mimeType: upload.mimeType ?? null,
          originalFilename: upload.originalFilename ?? null,
          size: upload.size ?? null,
        },
      })
      .then((response) => requireData(response, "获取文件上传URL"));
  }

  generateWebsiteUploadUrl(upload: UserverFileUpload): Promise<Result<UserverUploadFileUrl>> {
    return this.generateUploadUrl(null, upload);
  }

  async upload(
    content: ArrayBuffer | Uint8Array | Blob | ReadableStream<Uint8Array> | string,
    options: FileUploadOptions = {},
  ): Promise<Result<UserverFileData>> {
    const size = byteLength(content);
    const upload = await this.generateUploadUrl(options.accessId ?? null, {
      mimeType: options.mimeType,
      originalFilename: options.originalFilename,
      size: options.size ?? size,
    });
    if (upload.isf || !upload.data) {
      return upload.isf
        ? failure(upload.code, upload.msg)
        : failure("1", "获取文件上传URL失败：响应数据为空");
    }
    const file = upload.data;
    const sent = await this.http.upload({
      url: file.uploadUrl,
      body: content,
      contentType: options.mimeType,
      signal: options.signal,
    });
    if (sent.isf) {
      return failure(sent.code, "上传文件失败：" + sent.msg);
    }
    return success({
      id: file.id,
      filename: file.filename,
      originalFilename: file.originalFilename,
      mimeType: options.mimeType ?? null,
      size: options.size ?? size ?? file.size,
      url: file.downloadUrl,
    });
  }

  resolve(accessId: string, fileIds: number[]): Promise<Result<UserverFileData[]>> {
    return this.http
      .apiw<UserverFileData[]>("POST", "/file/resolve", { body: { accessId, fileIds } })
      .then((response) => requireData(response, "读取文件"));
  }

  delete(fileId: number, downloadUrl: string): Promise<Result<null>> {
    return this.http
      .apiw<null>("DELETE", "/file", { body: { fileId, downloadUrl } })
      .then((response) => requireData(response, "删除文件"));
  }
}

function byteLength(content: ArrayBuffer | Uint8Array | Blob | ReadableStream<Uint8Array> | string): number | null {
  if (typeof content === "string") {
    return Buffer.byteLength(content);
  }
  if (content instanceof ArrayBuffer) {
    return content.byteLength;
  }
  if (content instanceof Uint8Array) {
    return content.byteLength;
  }
  if (typeof Blob !== "undefined" && content instanceof Blob) {
    return content.size;
  }
  return null;
}
