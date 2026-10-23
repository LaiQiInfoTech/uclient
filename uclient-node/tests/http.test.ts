import { afterEach, describe, expect, it } from "vitest";

import { Userver } from "../src/index.js";
import { UserverConfig } from "../src/config.js";
import { startFakeUserver, sendEmpty, sendJson } from "./support/server.js";
import type { FakeUserver } from "./support/server.js";

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

let server: FakeUserver | null = null;

afterEach(async () => {
  await server?.close();
  server = null;
});

describe("http transport", () => {
  it("sends website credentials, JSON body and query", async () => {
    server = await startFakeUserver((request, response) => {
      sendJson(response, {
        code: "1",
        msg: "no error",
        data: { echoed: request.body },
        isf: false,
        att: [{ type: "EVENT", value: "updated" }],
      });
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.thread.list({ page: 2, size: 10, sectionUuid: "s 1" });

    expect(result.isf).toBe(false);
    expect(result.data).toEqual({ echoed: "" });
    const recorded = server.requests[0]!;
    expect(recorded.method).toBe("GET");
    expect(recorded.url.pathname).toBe("/apiw/w/7/thread");
    expect(recorded.url.searchParams.get("page")).toBe("2");
    expect(recorded.url.searchParams.get("size")).toBe("10");
    expect(recorded.url.searchParams.get("sectionUuid")).toBe("s 1");
    expect(recorded.headers["website-uuid"]).toBe("site-uuid");
    expect(recorded.headers["website-secret"]).toBe("site-secret");
    expect(recorded.headers["accept"]).toBe("application/json");
  });

  it("serializes POST bodies with JSON content type", async () => {
    server = await startFakeUserver((request, response) => {
      sendJson(response, { code: "1", msg: "no error", data: request.body, isf: false, att: [] });
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    await userver.user.loginByPassword("alice", "secret");

    const recorded = server.requests[0]!;
    expect(recorded.method).toBe("POST");
    expect(recorded.url.pathname).toBe("/apiw/w/7/login");
    expect(recorded.headers["content-type"]).toBe("application/json; charset=utf-8");
    expect(JSON.parse(recorded.body)).toEqual({ account: "alice", password: "secret", authType: "PASSWORD" });
  });

  it("treats an empty successful response as success without data", async () => {
    server = await startFakeUserver((_request, response) => sendEmpty(response));
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.mail.send({ to: ["a@b.c"], subject: "hi", content: "hello" });

    expect(result).toEqual({ code: "1", msg: "no error", data: null, isf: false });
  });

  it("maps an empty failed response to the HTTP status", async () => {
    server = await startFakeUserver((_request, response) => sendEmpty(response, 502));
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.mail.send({ to: ["a@b.c"], subject: "hi", content: "hello" });

    expect(result.isf).toBe(true);
    expect(result.code).toBe("502");
  });

  it("keeps a failed envelope from the server", async () => {
    server = await startFakeUserver((_request, response) => {
      sendJson(response, { code: "-1", msg: "邮箱不存在", isf: true, data: null, att: [] });
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.user.getUserInfo("alice");

    expect(result).toEqual({ code: "-1", msg: "获取用户信息失败：邮箱不存在", data: null, isf: true });
  });

  it("overrides a successful envelope when the HTTP status fails", async () => {
    server = await startFakeUserver((_request, response) => {
      sendJson(response, { code: "1", msg: "no error", data: { id: 1 }, isf: false, att: [] }, 500);
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.thread.get("t-1");

    expect(result).toEqual({ code: "500", msg: "读取主题失败：Internal Server Error", data: null, isf: true });
  });

  it("rejects a non envelope response", async () => {
    server = await startFakeUserver((_request, response) => {
      response.writeHead(200, { "Content-Type": "text/html" });
      response.end("<html>proxy error</html>");
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.thread.get("t-1");

    expect(result.code).toBe("INVALID_RESPONSE");
    expect(result.isf).toBe(true);
  });

  it("returns HTTP_ERROR when the request times out", async () => {
    server = await startFakeUserver(() => undefined);
    const userver = new Userver({ baseUrl: server.origin, website, timeoutMs: 30 });

    const result = await userver.thread.get("t-1");

    expect(result.code).toBe("HTTP_ERROR");
    expect(result.isf).toBe(true);
  });

  it("returns HTTP_ERROR for a refused connection", async () => {
    const userver = new Userver({ baseUrl: "http://127.0.0.1:1", website, timeoutMs: 200 });

    const result = await userver.thread.get("t-1");

    expect(result.code).toBe("HTTP_ERROR");
    expect(result.isf).toBe(true);
  });

  it("honours a caller abort signal", async () => {
    server = await startFakeUserver((request, response) => {
      if (request.url.pathname === "/s3/object") {
        return;
      }
      sendJson(response, {
        code: "1",
        msg: "no error",
        data: {
          id: 1,
          filename: "f",
          originalFilename: "a.png",
          size: 3,
          uploadUrl: "http://" + request.headers.host + "/s3/object",
          downloadUrl: "http://" + request.headers.host + "/s3/object",
        },
        isf: false,
        att: [],
      });
    });
    const userver = new Userver({ baseUrl: server.origin, website });
    const controller = new AbortController();
    setTimeout(() => controller.abort(), 20);

    const result = await userver.file.upload(new Uint8Array([1, 2, 3]), {
      mimeType: "image/png",
      originalFilename: "a.png",
      signal: controller.signal,
    });

    expect(result.code).toBe("HTTP_ERROR");
    expect(result.isf).toBe(true);
  });
});

describe("config", () => {
  it("derives apiw and apim urls from the origin", () => {
    const config = new UserverConfig({ baseUrl: "https://userver.example.com/", website });

    expect(config.origin).toBe("https://userver.example.com");
    expect(config.apiwUrl).toBe("https://userver.example.com/apiw");
    expect(config.apimUrl).toBe("https://userver.example.com/apim");
    expect(config.websiteId).toBe(7);
  });

  it("rejects a base url with a path", () => {
    expect(() => new UserverConfig({ baseUrl: "https://userver.example.com/api", website })).toThrow(
      "baseUrl must not contain a path, query or hash",
    );
  });

  it("rejects an incomplete website credential", () => {
    expect(() => new UserverConfig({ baseUrl: "https://userver.example.com", website: { id: 0, uuid: "u", secret: "s" } })).toThrow(
      "website.id must be a positive integer",
    );
    expect(() => new UserverConfig({ baseUrl: "https://userver.example.com", website: { id: 1, uuid: " ", secret: "s" } })).toThrow(
      "website.uuid is required",
    );
  });
});
