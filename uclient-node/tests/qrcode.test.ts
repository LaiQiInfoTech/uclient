import { describe, expect, it } from "vitest";

import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

const png = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+aDYQAAAAASUVORK5CYII=",
  "base64",
);

describe("public QR codes", () => {
  it("builds URLs from the configured origin and preserves encoded content", () => {
    const client = new Userver({
      baseUrl: "https://userver.example",
      apiwUrl: "https://apiw.example/override",
      apimUrl: "https://apim.example/override",
    });
    const content = "二维码 &x=%20+";
    const url = new URL(client.qrCodeUrl(content, { style: "a1", background: "transparent" }));

    expect(url.origin).toBe("https://userver.example");
    expect(url.pathname).toBe("/api/qrcode.png");
    expect([...url.searchParams]).toEqual([["content", content], ["style", "a1"], ["background", "transparent"]]);
    expect([...new URL(client.qrCodeUrl(content)).searchParams]).toEqual([["content", content], ["style", "a2"]]);
  });

  it("rejects blank content before fetching", async () => {
    const client = new Userver({
      baseUrl: "https://userver.example",
      fetch: async () => { throw new Error("unexpected request"); },
    });
    expect(() => client.qrCodeUrl(" ")).toThrow("QR code content is required");
    await expect(client.generateQrCode("\n\t")).rejects.toThrow("QR code content is required");
  });

  it("returns PNG bytes without an authorization header", async () => {
    const server = await startFakeUserver((_request, response) => {
      response.writeHead(200, { "Content-Type": "image/png" });
      response.end(png);
    });
    try {
      const withoutSite = new Userver({ baseUrl: server.origin });
      const withSite = new Userver({
        baseUrl: server.origin,
        website: { id: 1, uuid: "site-uuid", secret: "site-secret" },
      });
      expect(await withoutSite.generateQrCode("示例二维码")).toEqual(new Uint8Array(png));
      expect(await withSite.generateQrCode("hello", { style: "a2", background: "opaque" })).toEqual(new Uint8Array(png));
      expect(server.requests).toHaveLength(2);
      for (const request of server.requests) {
        expect(request.method).toBe("GET");
        expect(request.url.pathname).toBe("/api/qrcode.png");
        expect(request.headers.accept).toBe("image/png");
        expect(request.headers.authorization).toBeUndefined();
      }
      expect([...server.requests[1]!.url.searchParams]).toEqual([
        ["content", "hello"], ["style", "a2"], ["background", "opaque"],
      ]);
    } finally {
      await server.close();
    }
  });

  it("rejects an HTTP error and a non-PNG response", async () => {
    const server = await startFakeUserver((request, response) => {
      const status = request.url.searchParams.get("content") === "bad" ? 400 : 200;
      sendJson(response, { message: "not an image" }, status);
    });
    try {
      const client = new Userver({ baseUrl: server.origin });
      await expect(client.generateQrCode("bad")).rejects.toMatchObject({ code: "400" });
      await expect(client.generateQrCode("invalid")).rejects.toMatchObject({ code: "INVALID_RESPONSE" });
    } finally {
      await server.close();
    }
  });
});
