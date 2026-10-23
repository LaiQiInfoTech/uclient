import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { Userver } from "../src/index.js";
import { startFakeUserver, sendJson } from "./support/server.js";
import type { FakeUserver } from "./support/server.js";

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

let server: FakeUserver;
let userver: Userver;

beforeEach(async () => {
  server = await startFakeUserver((request, response) => {
    const origin = "http://" + request.headers.host;
    if (request.method === "PUT" && request.url.pathname === "/s3/file-1.png") {
      response.writeHead(200);
      response.end();
      return;
    }
    sendJson(response, {
      code: "1",
      msg: "no error",
      data: {
        id: 1,
        filename: "file-1.png",
        originalFilename: "a.png",
        size: 3,
        uploadUrl: origin + "/s3/file-1.png",
        downloadUrl: origin + "/files/file-1.png",
      },
      isf: false,
      att: [],
    });
  });
  userver = new Userver({ baseUrl: server.origin, website });
});

afterEach(async () => {
  await server.close();
});

describe("file upload", () => {
  it("creates an upload url, uploads bytes and returns file data", async () => {
    const result = await userver.file.upload(new Uint8Array([1, 2, 3]), {
      accessId: "alice",
      mimeType: "image/png",
      originalFilename: "a.png",
    });

    expect(result).toEqual({
      code: "1",
      msg: "no error",
      data: {
        id: 1,
        filename: "file-1.png",
        originalFilename: "a.png",
        mimeType: "image/png",
        size: 3,
        url: "http://127.0.0.1:" + new URL(server.origin).port + "/files/file-1.png",
      },
      isf: false,
    });
    expect(server.requests).toHaveLength(2);
    const create = server.requests[0]!;
    expect(JSON.parse(create.body)).toEqual({
      accessId: "alice",
      mimeType: "image/png",
      originalFilename: "a.png",
      size: 3,
    });
    const put = server.requests[1]!;
    expect(put.method).toBe("PUT");
    expect(put.url.pathname).toBe("/s3/file-1.png");
    expect(put.headers["content-type"]).toBe("image/png");
    expect(put.body).toBe("\u0001\u0002\u0003");
  });

  it("derives the size of a Blob", async () => {
    const result = await userver.file.upload(new Blob(["hello"]), { mimeType: "text/plain" });

    expect(result.isf).toBe(false);
    expect(JSON.parse(server.requests[0]!.body).size).toBe(5);
  });

  it("reports an upload failure with the storage status", async () => {
    server = await startFakeUserver((request, response) => {
      if (request.method === "PUT") {
        response.writeHead(403, "Forbidden");
        response.end();
        return;
      }
      sendJson(response, {
        code: "1",
        msg: "no error",
        data: {
          id: 2,
          filename: "f",
          originalFilename: "a.png",
          size: 3,
          uploadUrl: "http://" + request.headers.host + "/s3/f",
          downloadUrl: "http://" + request.headers.host + "/files/f",
        },
        isf: false,
        att: [],
      });
    });
    const uploader = new Userver({ baseUrl: server.origin, website });

    const result = await uploader.file.upload(new Uint8Array([1]), { mimeType: "image/png" });

    expect(result.isf).toBe(true);
    expect(result.code).toBe("403");
    expect(result.msg).toBe("上传文件失败：Forbidden");
  });
});
