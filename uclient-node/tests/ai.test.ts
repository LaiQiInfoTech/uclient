import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

it("generates text through the authenticated site endpoint and preserves reported usage", async () => {
  const data = { requestId: "run-1", model: "test-model", text: "成稿", usage: { inputTokens: 12, outputTokens: 8, totalTokens: 20 }, billingStatus: "NOT_SETTLED" };
  const server = await startFakeUserver((_request, response) => sendJson(response, { code: "1", msg: "ok", isf: false, data }));
  try {
    const client = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site", secret: "secret" } });
    const input = { accessId: "user-1", prompt: "写一句开场白", maxOutputTokens: 64 };
    expect(await client.ai.generateText(input)).toMatchObject({ isf: false, data });
    expect(server.requests[0]?.url.pathname).toBe("/apiw/w/7/ai/text");
    expect(server.requests[0]?.headers["website-secret"]).toBe("secret");
    expect(JSON.parse(server.requests[0]!.body)).toEqual(input);
  } finally {
    await server.close();
  }
});
