import { afterEach, beforeEach, expect, it, vi } from "vitest";
import { Userver } from "../src/index.js";
import { sendJson, startFakeUserver } from "./support/server.js";

beforeEach(() => {
  vi.stubGlobal("WebSocket", class extends EventTarget {
    close() { this.dispatchEvent(new Event("close")); }
  });
});

afterEach(() => { vi.unstubAllGlobals(); });

const website = { id: 7, uuid: "site", secret: "secret" };
const results = [
  { index: 0, riskLevel: "LOW", labels: ["risk"], error: null },
  { index: 1, riskLevel: null, labels: [], error: "service unavailable" },
  { index: 2, riskLevel: "NONE", labels: [], error: null },
];

it("uses the website API for synchronous and asynchronous batches", async () => {
  const server = await startFakeUserver((request, response) => sendJson(response, {
    code: "1", msg: "ok", isf: false, data: request.url.pathname.endsWith("/check") ? results : "job",
  }));
  try {
    const client = new Userver({baseUrl: server.origin, website});
    expect((await client.moderation.check("TEXT", ["one", "two", "one"])).data).toEqual(results);
    expect((await client.moderation.push("IMAGE", ["https://example.com/a.png"], "post")).data).toBe("job");
    expect(server.requests.map(request => [request.method, request.url.pathname, JSON.parse(request.body)])).toEqual([
      ["POST", "/apiw/w/7/moderation/check", {kind: "TEXT", items: ["one", "two", "one"], businessId: null}],
      ["POST", "/apiw/w/7/moderation/push", {kind: "IMAGE", items: ["https://example.com/a.png"], businessId: "post"}],
    ]);
    expect(server.requests.every(request => request.headers.authorization === "Basic c2l0ZTpzZWNyZXQ=")).toBe(true);
  } finally {
    await server.close();
  }
});

it("classifies each delivered item at each listener's threshold and unsubscribes independently", async () => {
  const client = new Userver({baseUrl: "https://userver.test", website});
  const low = {onViolation: vi.fn(), onPass: vi.fn(), onFailure: vi.fn()};
  const high = {onViolation: vi.fn(), onPass: vi.fn(), onFailure: vi.fn()};
  const stopLow = client.moderation.listen("LOW", low);
  const stopHigh = client.moderation.listen("HIGH", high);
  const event = { jobId: "job", businessId: "post", kind: "TEXT", results };
  const deliver = () => client.callback.handle("moderation-completed", new Request("https://site.test", {
    method: "POST", headers: {"Website-Uuid": "site", "Website-Secret": "secret"}, body: JSON.stringify(event),
  }));
  expect(await (await deliver()).text()).toBe("success");
  expect(low.onViolation).toHaveBeenCalledExactlyOnceWith(event, results[0]);
  expect(low.onFailure).toHaveBeenCalledExactlyOnceWith(event, results[1]);
  expect(low.onPass).toHaveBeenCalledExactlyOnceWith(event, results[2]);
  expect(high.onViolation).not.toHaveBeenCalled();
  expect(high.onPass.mock.calls.map(([, item]) => item.index)).toEqual([0, 2]);
  stopLow();
  await deliver();
  expect(low.onViolation).toHaveBeenCalledTimes(1);
  expect(high.onFailure).toHaveBeenCalledTimes(2);
  stopHigh();
  expect((await deliver()).status).toBe(404);
});

it("continues dispatching after a failed listener and reports the failed delivery", async () => {
  const client = new Userver({baseUrl: "https://userver.test", website});
  const remaining = vi.fn();
  const second = vi.fn();
  client.moderation.listen("LOW", {
    onViolation: () => { throw new Error("handler failed"); }, onFailure: remaining, onPass: remaining,
  });
  client.moderation.listen("HIGH", {onViolation: second, onPass: second, onFailure: second});
  const response = await client.callback.handle("moderation-completed", new Request("https://site.test", {
    method: "POST", headers: {"Website-Uuid": "site", "Website-Secret": "secret"},
    body: JSON.stringify({jobId: "job", businessId: null, kind: "TEXT", results}),
  }));
  expect(response.status).toBe(500);
  expect(remaining.mock.calls.map(([, item]) => item.index)).toEqual([1, 2]);
  expect(second.mock.calls.map(([, item]) => item.index)).toEqual([0, 1, 2]);
});
