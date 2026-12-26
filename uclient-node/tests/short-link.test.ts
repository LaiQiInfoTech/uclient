import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

it("creates a short link with the site's credentials", async () => {
  const target = "https://app.example.com/orders/1001";
  const server = await startFakeUserver((_request, response) =>
    sendJson(response, {
      code: "1",
      msg: "no error",
      isf: false,
      data: {
        code: "2",
        shortUrl: "https://short.example.com/s/2",
        targetUrl: target,
        createdTime: "2026-12-19T10:00:00Z",
      },
    }));
  try {
    const client = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site", secret: "secret" } });
    const created = await client.shortLink.create(target);
    expect(created.isf).toBe(false);
    expect(created.data?.code).toBe("2");
    expect(created.data?.shortUrl).toBe("https://short.example.com/s/2");
    expect(created.data?.targetUrl).toBe(target);
    expect(server.requests.map(r => [r.method, r.url.pathname, r.body && JSON.parse(r.body)])).toEqual([
      ["POST", "/api/short-link", { targetUrl: target }],
    ]);
    expect(server.requests.every(r => r.headers.authorization === "Bearer secret")).toBe(true);
  } finally {
    await server.close();
  }
});
