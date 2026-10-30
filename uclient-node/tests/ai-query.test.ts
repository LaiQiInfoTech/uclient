import { expect, it } from "vitest";
import { Userver } from "../src/index.js";
import { startFakeUserver, sendJson } from "./support/server.js";

it("sends AI policy user and reversal remark as query parameters", async () => {
  const server = await startFakeUserver((_request, response) => sendJson(response, { code: "1", isf: false, data: {} }));
  try {
    const userver = new Userver({ baseUrl: server.origin, website: { id: 7, uuid: "site", secret: "secret" } });
    await userver.ai.getPolicy(123);
    await userver.ai.reverseTransfer("ledger", "退回余额");
    expect(server.requests[0]?.url.searchParams.get("userId")).toBe("123");
    expect(server.requests[1]?.url.searchParams.get("remark")).toBe("退回余额");
  } finally { await server.close(); }
});
