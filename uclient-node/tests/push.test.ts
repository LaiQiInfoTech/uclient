import { afterEach, expect, it, vi } from "vitest";
import { Userver } from "../src/index.js";

const credentials = { id: 8, uuid: "site", secret: "token" };
const createClient = () => new Userver({ baseUrl: "https://userver.test", website: credentials });

class Socket extends EventTarget {
  static readonly OPEN = 1;
  readonly readyState = 1;
  static instances: Socket[] = [];
  readonly sent: string[] = [];
  constructor(readonly url: URL) {
    super();
    Socket.instances.push(this);
  }
  send(text: string) { this.sent.push(text); }
  close() { this.dispatchEvent(new Event("close")); }
  receive(data: object) {
    this.dispatchEvent(new MessageEvent("message", { data: JSON.stringify(data) }));
  }
}

afterEach(() => {
  vi.unstubAllGlobals();
  vi.useRealTimers();
  Socket.instances = [];
});

it("routes authenticated HTTP callbacks to the same listener registry", async () => {
  const client = createClient();
  const listener = vi.fn();
  const stop = client.on("payment", listener);
  const headers = { "Website-Uuid": "site", "Website-Secret": "token", "X-Userver-Event-Id": "id" };
  const request = (secret: string) => new Request("https://example.test/userver/callback/payment", {
    method: "POST", headers: { ...headers, "Website-Secret": secret }, body: '{"amount":12}',
  });
  expect((await client.callback.handle("payment", request("wrong"))).status).toBe(403);
  expect(await (await client.callback.handle("payment", request("token"))).text()).toBe("success");
  expect(listener).toHaveBeenCalledExactlyOnceWith({ amount: 12 }, "id");
  stop();
  expect((await client.callback.handle("payment", request("token"))).status).toBe(404);
});

it("multiplexes listeners and reconnects only in WebSocket mode", async () => {
  vi.useFakeTimers();
  vi.stubGlobal("WebSocket", Socket);
  const client = createClient();
  const payment = vi.fn();
  const mail = vi.fn(() => { throw new Error("temporary failure"); });
  client.on("payment", payment);
  client.on("mail", mail);
  client.callback.connect();
  client.callback.connect();
  const socket = Socket.instances[0]!;
  expect(Socket.instances).toHaveLength(1);
  expect(String(socket.url)).toBe("wss://userver.test/ws/userver/push");
  socket.dispatchEvent(new Event("open"));
  expect(JSON.parse(socket.sent[0]!)).toEqual({ scope: "8", authorization: "Bearer token" });
  socket.receive({ mode: "WEBSOCKET" });
  socket.receive({ id: "one", type: "payment", data: {} });
  socket.receive({ id: "two", type: "mail", data: {} });
  await vi.advanceTimersByTimeAsync(0);
  expect(socket.sent.slice(1).map(frame => JSON.parse(frame))).toEqual(expect.arrayContaining([
    { id: "one", success: true }, { id: "two", success: false },
  ]));
  socket.close();
  await vi.advanceTimersByTimeAsync(1_000);
  expect(Socket.instances).toHaveLength(2);
  Socket.instances[1]!.receive({ mode: "HTTP_CALLBACK" });
  await vi.advanceTimersByTimeAsync(1_000);
  expect(Socket.instances).toHaveLength(2);
  client.callback.close();
});
