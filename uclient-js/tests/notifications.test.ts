import { afterEach, expect, it, vi } from "vitest";
import { createNotificationBinding } from "../src/notifications.js";

afterEach(() => { vi.useRealTimers(); vi.restoreAllMocks(); });

it("uses the same lifecycle for a server session transport and disposes listeners", async () => {
  const events = new EventTarget();
  const transport = vi.fn().mockResolvedValue(undefined);
  const binding = createNotificationBinding({
    root: Object.assign(events, { web_shell: { jiguang: { getState: async () => ({ installationId: "i", registrationId: "t", privacyConsent: "granted", notificationPermission: "granted", enabled: true }) } } }),
    application: "demo-app", channels: ["demo-app"], credentials: () => ({ owner: "alice" }), transport,
  });
  await binding.sync();
  expect(transport).toHaveBeenCalledWith("PUT", { owner: "alice" }, { application: "demo-app", installation: "i", token: "t", enabled: true, channels: ["demo-app"] });
  binding.dispose();
  events.dispatchEvent(new Event("focus"));
  await binding.sync();
  expect(transport).toHaveBeenCalledTimes(1);
});

it("binds after login, follows delayed tokens and serializes logout after binding", async () => {
  const events = new EventTarget();
  let token: string | null = null;
  let state = { installationId: "install", registrationId: null as string | null, privacyConsent: "granted", notificationPermission: "granted", enabled: true };
  const requests: { method: string; token: string; body: any }[] = [];
  const native = { getState: async () => state };
  const binding = createNotificationBinding({
    root: Object.assign(events, { web_shell: { jiguang: native } }),
    path: "/device", application: "android", channels: ["site-b"], tokenHeader: "Access-Authorization",
    credentials: () => token && { token, owner: token },
    fetch: async (_url: string, init: any) => {
      requests.push({ method: init.method, token: init.headers["Access-Authorization"], body: init.body && JSON.parse(init.body) });
      return new Response(JSON.stringify({ isf: false }));
    },
  });
  await binding.sync();
  token = "alice";
  await binding.sync();
  expect(requests).toHaveLength(0);
  state.registrationId = "push-token";
  await binding.sync();
  await binding.sync();
  expect(requests).toHaveLength(1);
  expect(requests[0].body).toMatchObject({ token: "push-token", channels: ["site-b"] });
  token = "bob";
  await binding.sync();
  expect(requests.map(r => [r.method, r.token])).toEqual([["PUT", "alice"], ["PUT", "bob"]]);
  await binding.detach();
  expect(requests.at(-1)).toMatchObject({ method: "DELETE", token: "bob" });
});

it("retries a failed binding when the network returns without asking for permission", async () => {
  vi.useFakeTimers();
  const events = new EventTarget();
  const source = new Error("offline");
  const log = vi.spyOn(console, "error").mockImplementation(() => {});
  const fetcher = vi.fn().mockRejectedValueOnce(source).mockResolvedValue(new Response('{"isf":false}'));
  const binding = createNotificationBinding({
    root: Object.assign(events, { web_shell: { jiguang: { getState: async () => ({ installationId: "i", registrationId: "t", privacyConsent: "granted", notificationPermission: "granted", enabled: true }) } } }),
    path: "/device", application: "android", channels: ["frontend"], tokenHeader: "Access-Authorization",
    credentials: () => ({ token: "alice", owner: "alice" }), fetch: fetcher,
  });
  await binding.sync();
  expect(log).toHaveBeenCalledWith("Userver notification synchronization failed", source);
  events.dispatchEvent(new Event("online"));
  await binding.sync();
  expect(fetcher).toHaveBeenCalledTimes(2);
});

it("skips binding and logout requests for a client with no declared channels", async () => {
  const getState = vi.fn().mockResolvedValue({ installationId: "i", registrationId: "t", privacyConsent: "granted", notificationPermission: "granted", enabled: true });
  const transport = vi.fn();
  const binding = createNotificationBinding({
    root: Object.assign(new EventTarget(), { web_shell: { jiguang: { getState } } }),
    application: "android", channels: [], credentials: () => ({ owner: "alice" }), transport,
  });
  await binding.sync();
  await binding.detach();
  expect(getState).not.toHaveBeenCalled();
  expect(transport).not.toHaveBeenCalled();
});
