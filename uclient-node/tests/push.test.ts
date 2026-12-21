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

it("requires a site identity only for site subscriptions", () => {
  const client = new Userver({ baseUrl: "https://userver.test" });
  expect(() => client.on("payment", vi.fn())).toThrow("Bind a website credential");
});

it("routes authenticated HTTP callbacks to the same listener registry", async () => {
  vi.stubGlobal("WebSocket", Socket);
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

it("shares a connection from first subscription to last unsubscribe across transport changes", async () => {
  vi.useFakeTimers();
  vi.stubGlobal("WebSocket", Socket);
  const client = createClient();
  const payment = vi.fn();
  const mail = vi.fn(() => { throw new Error("temporary failure"); });
  const stopPayment = client.on("payment", payment);
  const stopMail = client.on("mail", mail);
  const socket = Socket.instances[0]!;
  expect(Socket.instances).toHaveLength(1);
  expect(String(socket.url)).toBe("wss://userver.test/ws/userver/push");
  socket.dispatchEvent(new Event("open"));
  expect(JSON.parse(socket.sent[0]!)).toEqual({ scope: "8", authorization: "Basic c2l0ZTp0b2tlbg==" });
  const callback = (id: string) => client.callback.handle("payment", new Request("https://example.test/userver/callback/payment", {
    method: "POST", headers: { "Website-Uuid": "site", "Website-Secret": "token", "X-Userver-Event-Id": id },
    body: "{}",
  }));
  expect((await callback("http")).status).toBe(200);
  socket.receive({ id: "one", type: "payment", data: {} });
  socket.receive({ id: "two", type: "mail", data: {} });
  await vi.advanceTimersByTimeAsync(0);
  expect(socket.sent.slice(1).map(frame => JSON.parse(frame))).toEqual(expect.arrayContaining([
    { id: "one", success: true }, { id: "two", success: false },
  ]));
  expect((await callback("http-again")).status).toBe(200);
  expect(payment.mock.calls.map(([, id]) => id)).toEqual(["http", "one", "http-again"]);
  expect(Socket.instances).toHaveLength(1);
  stopMail();
  socket.close();
  await vi.advanceTimersByTimeAsync(1_000);
  expect(Socket.instances).toHaveLength(2);
  const close = vi.spyOn(Socket.instances[1]!, "close");
  stopPayment();
  expect(close).toHaveBeenCalledOnce();
  await vi.advanceTimersByTimeAsync(1_000);
  expect(Socket.instances).toHaveLength(2);
});
