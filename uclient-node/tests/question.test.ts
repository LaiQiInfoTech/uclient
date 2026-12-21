import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

it("creates, reads and answers a question with the site's credentials", async () => {
  const server = await startFakeUserver((_request, response) =>
    sendJson(response, { code: "1", msg: "ok", isf: false, data: { uuid: "q" } }));
  try {
    const client = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site", secret: "secret" } });
    expect((await client.question.create("询问")).data?.uuid).toBe("q");
    await client.question.get("q");
    await client.question.answer("q", "回答");
    expect(server.requests.map(r => [r.method, r.url.pathname, r.body && JSON.parse(r.body)])).toEqual([
      ["POST", "/apiw/w/7/question", { question: "询问" }],
      ["GET", "/apiw/w/7/question/q", ""],
      ["PUT", "/apiw/w/7/question/q/answer", { answer: "回答" }],
    ]);
    expect(server.requests.every(r => r.headers.authorization === "Basic c2l0ZTpzZWNyZXQ=")).toBe(true);
  } finally {
    await server.close();
  }
});
