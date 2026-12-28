---
description: 用 Userver 站点接口上传、读取和删除文件，选择服务端上传或预签名直传，并按用户管理附件。
---

# 文件

将文件上传到 Userver，为站点用户保存附件并按文件 ID 读取。小文件可使用 SDK 一次上传。大文件或由浏览器直传的场景可在服务端申请预签名上传地址，再由客户端上传原始文件。

先按 [快速开始](/getting-started) 初始化服务端 SDK。下文用 `userver` 表示已初始化的客户端。

## 上传与读取附件

### Node

```ts
import { readFile } from 'node:fs/promises'

const imageBytes = await readFile('cat.png')
const uploaded = await userver.file.upload(imageBytes, {
  accessId,
  mimeType: 'image/png',
  originalFilename: 'cat.png',
})
if (uploaded.isf || !uploaded.data) throw new Error(uploaded.msg)

const resolved = await userver.file.resolve(accessId, [uploaded.data.id])
if (resolved.isf) throw new Error(resolved.msg)
console.log(resolved.data)


### Java

上传站点文件时可直接使用 `UserverFileUploader`。

```java
UserverFileUploader uploader = new UserverFileUploader(userver);
UploadedFile uploaded = uploader.upload(Path.of("cat.png"), "image/png", "cat.png", Files.size(Path.of("cat.png")));
System.out.println(uploaded.fileId());


`accessId` 是附件所属用户在本站的标识。Java 可用 `userver.generateFileUploadUrl(accessId, new UserverFileUpload("image/png", "cat.png", size))` 申请属于该用户的上传地址。服务端保存上传成功后的文件 ID，需要重新读取用户文件时，用同一用户标识调用 `userver.resolveFiles(accessId, fileIds)`。

## 预签名地址与删除

Node 可用 `userver.file.generateUploadUrl(accessId, { mimeType, originalFilename, size })` 获取 `uploadUrl`、`downloadUrl` 和文件 ID。向上传地址发送原始文件，使用申请时相同的 MIME 类型。独立站点文件可以使用 `generateWebsiteUploadUrl` 申请。预签名上传失败时，检查地址是否过期、文件类型是否一致，再重新申请地址。

删除时，Node 使用 `userver.file.delete(fileId, downloadUrl)`，Java 使用 `uploader.delete(uploaded)`。先确认文件未被业务记录引用。
