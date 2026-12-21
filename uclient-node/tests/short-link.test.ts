import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

it("creates a short link with the site's credentials", async () => {
  const target = "https://next.firco.cn/manage/magent?view=task&task=abc&from=task-notification";
  const server = await startFakeUserver((_request, response) =>
    sendJson(response, {
      code: "1",
      msg: "no error",
      isf: false,
      data: {
        code: "2",
        shortUrl: "https://next.firco.cn/s/2",
        targetUrl: target,
        createdTime: "2026-12-19T10:00:00Z",
      },
    }));
  try {
    const client = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site", secret: "secret" } });
    const created = await client.shortLink.create(target);
    expect(created.isf).toBe(false);
    expect(created.data?.code).toBe("2");
    expect(created.data?.shortUrl).toBe("https://next.firco.cn/s/2");
    expect(created.data?.targetUrl).toBe(target);
    expect(server.requests.map(r => [r.method, r.url.pathname, r.body && JSON.parse(r.body)])).toEqual([
      ["POST", "/api/short-link", { targetUrl: target }],
    ]);
    expect(server.requests.every(r => r.headers.authorization === "Basic c2l0ZTpzZWNyZXQ=")).toBe(true);
  } finally {
    await server.close();
  }
});
