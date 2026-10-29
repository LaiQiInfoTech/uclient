import { afterEach, describe, expect, it } from "vitest";

import { Userver } from "../src/index.js";
import { startFakeUserver, sendJson } from "./support/server.js";
import type { FakeUserver } from "./support/server.js";

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

let server: FakeUserver | null = null;

afterEach(async () => {
  await server?.close();
  server = null;
});

describe("ai policy", () => {
  it.each([null, { userId: 42, dailyKeyLimit: 2, monthlyKeyLimit: 10 }])(
    "accepts successful optional policy %j",
    async (data) => {
      server = await startFakeUserver((_request, response) => {
        sendJson(response, { code: "1", msg: "no error", data, isf: false, att: [] });
      });
      const userver = new Userver({ baseUrl: server.origin, website });

      const result = await userver.ai.getPolicy(42);

      expect(result.isf).toBe(false);
      expect(result.data).toEqual(data);
      expect(server.requests[0]!.url.searchParams.get("userId")).toBe("42");
    },
  );

  it("preserves policy authentication failure", async () => {
    server = await startFakeUserver((_request, response) => {
      sendJson(response, { code: "AUTH_FAILED", msg: "invalid site", data: null, isf: true, att: [] });
    });
    const userver = new Userver({ baseUrl: server.origin, website });

    const result = await userver.ai.getPolicy();

    expect(result.isf).toBe(true);
    expect(result.code).toBe("AUTH_FAILED");
  });
});
