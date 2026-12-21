import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { startFakeUserver, sendJson } from "./support/server.js";

it("binds the created thread and patches only its title", async () => {
  const server = await startFakeUserver((_request, response) =>
    sendJson(response, { code: "1", msg: "ok", isf: false, data: { uuid: "topic" } }));
  try {
    const site = new Userver({ baseUrl: server.origin, website: { id: 17, uuid: "site", secret: "secret" } });
    const topic = await site.createUthread({ title: "Original", content: "Body" });
    expect(topic.uuid).toBe("topic");
    await topic.updateTitle("Edited");
    expect(server.requests.map(r => [r.method, r.url.pathname])).toEqual([
      ["POST", "/apiw/w/17/thread"], ["PATCH", "/apiw/w/17/thread/topic"],
    ]);
    expect(JSON.parse(server.requests[1]!.body)).toEqual({ title: "Edited" });
    expect(server.requests[1]!.headers.authorization).toBe("Basic c2l0ZTpzZWNyZXQ=");
  } finally {
    await server.close();
  }
});

it("binds question and mailbox operations to the site and entity", async () => {
  const server = await startFakeUserver((_request, response) =>
    sendJson(response, { code: "1", msg: "ok", isf: false, data: { uuid: "q1" } }));
  try {
    const site = new Userver({ baseUrl: server.origin, website: { id: 17, uuid: "site", secret: "secret" } });
    const question = await site.createUquestion("Where?");
    await question.answer("Here");
    await site.umailbox(31).sync();
    expect(server.requests.map(r => r.url.pathname)).toEqual([
      "/apiw/w/17/question", "/apiw/w/17/question/q1/answer", "/apiw/w/17/mailbox/31/sync",
    ]);
  } finally { await server.close(); }
});
