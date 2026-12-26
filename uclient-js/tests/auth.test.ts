import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { afterEach, describe, expect, it, vi } from "vitest";
import {
  connectUserverAuth,
  createUserverAuth,
  getUserverDeviceId,
  getUserverDeviceIdentity,
} from "../src/index.js";
import type { createUserverQrCode, UserverResponse } from "@laiqi/uclient-js";

type AuthFactory = (config: Record<string, unknown>) => {
  getUserInfo(): Record<string, unknown> | null;
  fetch: typeof fetch;
  getState(): { info: Record<string, unknown> | null; status: string };
  login(options?: { redirect?: string }): string;
  logout(options?: { redirect?: string | false }): Promise<void>;
  buildAccountLink(redirect?: string): string;
  buildWalletLink(redirect?: string): string;
  buildArticleLink(uuid: string): string;
  openArticle(uuid: string): Promise<string>;
  on(type: "change" | "event", listener: (value: unknown) => void): () => void;
  off(type: "change" | "event", listener: (value: unknown) => void): void;
  handleCallback(): Promise<{
    handled: boolean;
    redirect: string | null;
    cleanUrl: string | null;
  }>;
};

type AuthConnector = (config: Record<string, unknown>) => Promise<{
  auth: ReturnType<AuthFactory>;
  track(key: string): Promise<void>;
  result: {
    handled: boolean;
    redirect: string | null;
    cleanUrl: string | null;
  };
  bootstrap: { websiteId: number; userverOrigin: string; trackPath: string };
}>;

describe("Userver browser auth SDK", () => {
  afterEach(() => vi.unstubAllGlobals());
  it("checks bootstrap and later auth response statuses before decoding bodies", async () => {
    vi.stubGlobal("window", createBrowser("https://store.example.test/m/"));
    const gateway = { status: 503, json: vi.fn().mockResolvedValue({ msg: "service-specific failure" }) };
    const fetcher = vi.fn().mockResolvedValueOnce(Response.json({
      data: { websiteId: 2, userverOrigin: "https://accounts.example.test", trackPath: "/track" },
    })).mockResolvedValueOnce(gateway);
    const checkResponse = vi.fn(async (status: number, _request: unknown, response: UserverResponse) => {
      if (status === 503) {
        const body = await response.json();
        throw new Error("unavailable gateway", { cause: body.msg });
      }
    });
    const client = await connectUserverAuth({
      site: "site-a",
      appBasePath: "/m",
      baseUrl: "https://store.example.test",
      fetch: fetcher,
      checkResponse,
    });

    await expect(client.auth.createLoginSession()).rejects.toMatchObject({ message: "unavailable gateway", cause: "service-specific failure" });
    expect(checkResponse).toHaveBeenNthCalledWith(1, 200, "/api/site-a/userver/auth-bootstrap", expect.any(Response));
    expect(checkResponse).toHaveBeenNthCalledWith(2, 503, "https://accounts.example.test/api/w/2/user-session", gateway);
    expect(gateway.json).toHaveBeenCalledTimes(1);
    client.auth.dispose();
  });

  it("preserves the default service error when no response check is supplied", async () => {
    vi.stubGlobal("window", createBrowser("https://store.example.test/m/"));
    const fetcher = vi.fn().mockResolvedValueOnce(Response.json({
      data: { websiteId: 2, userverOrigin: "https://accounts.example.test", trackPath: "/track" },
    })).mockResolvedValueOnce(Response.json({ isf: true, msg: "service-specific failure" }, { status: 503 }));
    const client = await connectUserverAuth({
      site: "site-a", appBasePath: "/m", baseUrl: "https://store.example.test", fetch: fetcher,
    });

    await expect(client.auth.createLoginSession()).rejects.toThrow("service-specific failure");
    client.auth.dispose();
  });
  it("opens an article through a one-time session without putting the access token in its URL", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 3600 });
    browser.localStorage.setItem("userver:2:access_token", token);
    const auth = loadFactory(browser)({ ...config(2), fetch: async (url: string) => new Response(JSON.stringify({ code: "1", isf: false, data: url.endsWith('/user-session') ? { sessionId: "one-time" } : { user: { accessId: "alice" }, accessToken: { accessToken: token } } })) });
    expect(auth.buildArticleLink("article-uuid")).toBe("http://localhost:9999/pagew/w/2/article/article-uuid");
    const target = new URL(await auth.openArticle("article-uuid"));
    expect(target.searchParams.get("handoff")).toBe("one-time");
    expect(target.searchParams.get("continue")).toBe(auth.buildArticleLink("article-uuid"));
    expect(target.toString()).not.toContain(token);
  });
  it("keeps site credentials and response attachments scoped to the configured origin", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 3600 });
    browser.localStorage.setItem("userver:1:access_token", token);
    const fetcher = vi.fn(async (_input: RequestInfo | URL, _init?: RequestInit) => new Response(JSON.stringify({ att: [{ type: "ACCESS_TOKEN", value: "foreign-token" }] }), { headers: { "content-type": "application/json" } }));
    const auth = loadFactory(browser)({ websiteId: 1, userverOrigin: "http://localhost", redirect: "/app/site-b/", fetch: fetcher });
    await auth.fetch("https://other.example/api");
    expect(new Headers(fetcher.mock.calls[0]?.[1]?.headers).get("access-authorization")).toBeNull();
    expect(browser.localStorage.getItem("userver:1:access_token")).toBe(token);
  });
  it("automatically binds the native device after a login callback and detaches before logout", async () => {
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 3600 });
    const browser = createBrowser("http://localhost/app/site-b/?access_token=" + token);
    Object.assign(browser, { web_shell: { jiguang: { getState: async () => ({
      enabled: true, privacyConsent: "granted", notificationPermission: "granted",
      installationId: "install", registrationId: "push",
    }) } } });
    const fetcher = vi.fn(async () => new Response('{"isf":false}'));
    const auth = loadFactory(browser)({ websiteId: 1, userverOrigin: "http://localhost",
      redirect: "/app/site-b/", notificationDevicePath: "/api/site-b/userver/notification/device",
      notificationApplication: "android", notificationChannels: ["frontend"], fetch: fetcher });
    await auth.handleCallback();
    await vi.waitFor(() => expect(fetcher).toHaveBeenCalledTimes(1));
    expect(fetcher.mock.calls[0]).toBeDefined();
    await auth.logout({ redirect: false });
    expect(fetcher).toHaveBeenCalledTimes(2);
    expect(browser.localStorage.getItem("userver:1:access_token")).toBeNull();
  });

  it("exports the public API from the npm module entry", () => {
    expect(createUserverAuth).toBeTypeOf("function");
    expect(connectUserverAuth).toBeTypeOf("function");
    expect(getUserverDeviceIdentity).toBeTypeOf("function");
    expect(getUserverDeviceId).toBeTypeOf("function");
  });

  it("exposes the factory and high-level connector in script mode", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");

    loadFactory(browser);

    expect(browser.createUserverAuth).toBeTypeOf("function");
    expect(browser.connectUserverAuth).toBeTypeOf("function");
    expect(browser.getUserverDeviceIdentity).toBeTypeOf("function");
    expect(browser.getUserverDeviceId).toBeTypeOf("function");
    expect(browser.createUserverQrCode).toBeTypeOf("function");
    await expect(browser.userverDeviceReady).resolves.toBe("browser-device-id");
    expect(browser.UserverAuth).toBeUndefined();
    expect(browser.UserAuthManager).toBeUndefined();
    expect(browser.logout).toBeUndefined();
  });

  it("keeps public QR code and explicit credential omission anonymous in script mode", async () => {
    const browser = createBrowser("http://localhost/page/index");
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 3600 });
    browser.localStorage.setItem("userver:52:access_token", token);
    browser.document.currentScript = {
      dataset: { userverSite: "site-a", appBasePath: "/", authRequired: "false" },
    };
    const png = Uint8Array.of(137, 80, 78, 71).buffer;
    const nativeFetch = vi.fn(async (input: RequestInfo | URL, _init?: RequestInit) => {
      const rawUrl = input instanceof Request ? input.url : String(input);
      if (rawUrl.includes("auth-bootstrap")) {
        return Response.json({ isf: false, data: {
          websiteId: 52, userverOrigin: "http://localhost", trackPath: "/api/userver/track",
        } });
      }
      if (rawUrl.includes("/api/qrcode.png")) {
        return new Response(png, { headers: { "Content-Type": "image/png" } });
      }
      return Response.json({ isf: false, data: "ok" });
    });
    browser.fetch = nativeFetch as typeof fetch;
    loadSdk(browser);
    await browser.userverAuthReady;
    nativeFetch.mockClear();

    await browser.fetch("/api/private");
    const privateHeaders = new Headers(nativeFetch.mock.calls[0]?.[1]?.headers);
    expect(privateHeaders.get("access-authorization")).toBe(token);
    expect(privateHeaders.has("userver-device-id")).toBe(true);

    await browser.fetch("/api/public", { credentials: "omit" });
    const request = new Request("http://localhost/api/public", { credentials: "omit" });
    await browser.fetch(request);
    expect(nativeFetch).toHaveBeenNthCalledWith(2, "/api/public", { credentials: "omit" });
    expect(nativeFetch).toHaveBeenNthCalledWith(3, request, {});

    const interceptedFetch = vi.fn();
    browser.fetch = interceptedFetch as typeof fetch;
    const qr = browser.createUserverQrCode!();
    await expect(qr.generateQrCode("hello")).resolves.toEqual(png);
    expect(interceptedFetch).not.toHaveBeenCalled();
    const [url, init] = nativeFetch.mock.calls[3] ?? [];
    expect(url).toBe(qr.qrCodeUrl("hello"));
    expect(init?.credentials).toBe("omit");
    expect(new Headers(init?.headers).has("access-authorization")).toBe(false);
    expect(new Headers(init?.headers).has("userver-device-id")).toBe(false);
  });

  it("keeps script authentication available when device storage is blocked", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.getItem = () => {
      throw new Error("blocked storage");
    };

    expect(() => loadFactory(browser)).not.toThrow();

    expect(browser.createUserverAuth).toBeTypeOf("function");
    expect(browser.connectUserverAuth).toBeTypeOf("function");
    expect(browser.__userverFetchInstalled).toBe(true);
    await expect(browser.userverAuthReady).resolves.toBeNull();
    await expect(browser.userverDeviceReady).rejects.toThrow("blocked storage");
  });

  it("auto-connects Mustache pages and owns same-origin fetch authentication", async () => {
    const browser = createBrowser("http://localhost/page/index");
    const nativeFetch = vi.fn(async (input: RequestInfo | URL) => {
      if (String(input) === "/api/site-a/userver/auth-bootstrap") {
        return new Response(JSON.stringify({
          isf: false,
          data: {
            websiteId: 1,
            userverOrigin: "http://localhost:9999",
            trackPath: "/api/userver/track",
          },
        }), {
          headers: { "Content-Type": "application/json" },
        });
      }
      return new Response(JSON.stringify({ isf: false, data: "ok" }), {
        headers: { "Content-Type": "application/json" },
      });
    });
    browser.fetch = nativeFetch as typeof fetch;
    browser.document.currentScript = {
      dataset: {
        userverSite: "site-a",
        appBasePath: "/",
        authRequired: "false",
      },
    };

    loadSdk(browser);
    const auth = await browser.userverAuthReady;
    const response = await browser.fetch("/api/example");

    expect(auth).not.toBeNull();
    expect(auth).toHaveProperty("getAccessToken");
    expect(auth).not.toHaveProperty("getAuthHeaders");
    await expect(response.json()).resolves.toMatchObject({ data: "ok" });
    expect(nativeFetch).toHaveBeenNthCalledWith(
      1,
      "/api/site-a/userver/auth-bootstrap",
      { headers: { Accept: "application/json" } },
    );
    expect(nativeFetch).toHaveBeenCalledTimes(2);
  });

  it("adds the optional browser device id to anonymous business requests", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const request = vi.fn(async (_input: RequestInfo | URL, _init?: RequestInit) => new Response(JSON.stringify({ isf: false }), {
      headers: { "Content-Type": "application/json" },
    }));
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: request,
    });

    await auth.fetch("/api/site-b/report/report-1");

    const init = request.mock.calls[0]?.[1] as RequestInit;
    expect(new Headers(init.headers).get("Userver-Device-Id")).toBe("browser-device-id");
    expect(new Headers(init.headers).has("Access-Authorization")).toBe(false);
  });

  it("keeps business requests usable when the optional device id is unavailable", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const readStorage = browser.localStorage.getItem.bind(browser.localStorage);
    browser.localStorage.getItem = key => {
      if (key === "userver:device-identity") {
        throw new Error("blocked device storage");
      }
      return readStorage(key);
    };
    const request = vi.fn(async (_input: RequestInfo | URL, _init?: RequestInit) => new Response(JSON.stringify({ isf: false }), {
      headers: { "Content-Type": "application/json" },
    }));
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: request,
    });

    await expect(auth.fetch("/api/site-b/report/report-1")).resolves.toBeInstanceOf(Response);

    const init = request.mock.calls[0]?.[1] as RequestInit;
    expect(new Headers(init.headers).has("Userver-Device-Id")).toBe(false);
  });

  it("accepts a login callback directly on a protected server-rendered page", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-a-user",
    });
    const browser = createBrowser(
      `http://localhost/create_zone_request?access_token=${token}`,
    );
    browser.fetch = vi.fn(async () => new Response(JSON.stringify({
      isf: false,
      data: {
        websiteId: 52,
        userverOrigin: "http://localhost",
        trackPath: "/api/userver/track",
      },
    }), {
      headers: { "Content-Type": "application/json" },
    })) as typeof fetch;
    browser.document.currentScript = {
      dataset: {
        userverSite: "site-a",
        appBasePath: "/",
        authRequired: "true",
      },
    };

    loadSdk(browser);
    const auth = await browser.userverAuthReady;

    expect(auth?.getState().status).toBe("valid");
    expect(browser.location.href).toBe("http://localhost/create_zone_request");
  });

  it("does not carry the logout callback into subsequent login destinations", async () => {
    const cleanUrl = "http://localhost/create_zone_request?view=task#details";
    const callbackUrl = "http://localhost/create_zone_request?view=task&logout=1#details";
    const browser = createBrowser(callbackUrl);
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 3600 });
    browser.localStorage.setItem("userver:52:access_token", token);
    browser.fetch = vi.fn(async () => Response.json({
      data: { websiteId: 52, userverOrigin: "http://localhost", trackPath: "/api/userver/track" },
    })) as typeof fetch;
    browser.document.currentScript = {
      dataset: { userverSite: "site-a", appBasePath: "/", authRequired: "true" },
    };

    loadSdk(browser);
    const auth = await browser.userverAuthReady;

    expect(auth?.getState().status).toBe("unauthenticated");
    expect(new URL(browser.location.href).searchParams.get("redirect")).toBe(cleanUrl);
    const login = new URL(auth!.login());
    const defaultCallback = new URL(login.searchParams.get("redirect")!);
    expect(defaultCallback.searchParams.get("redirect")).toBe("/create_zone_request?view=task#details");
  });

  it("cleans callback credentials without restoring a stale SPA route or history state", async () => {
    const token = jwt({ accessId: "alice", exp: Math.floor(Date.now() / 1000) + 86400 });
    const browser = createBrowser(`http://localhost/app/app-b/?access_token=${token}#/page/entry/index?view=me`);
    const sdk = loadSdk(browser);
    const replacement = vi.spyOn(browser.history, "replaceState");
    const fetcher = async () => {
      const current = new URL(browser.location.href);
      current.hash = "#/?view=me";
      browser.location.href = current.toString();
      return new Response(JSON.stringify({ isf: false, data: {
        websiteId: 52, userverOrigin: "http://localhost", trackPath: "/api/userver/track",
      } }), { headers: { "Content-Type": "application/json" } });
    };
    const connection = await sdk.connect({ site: "site-a", appBasePath: "/app/app-b", fetch: fetcher });
    expect(connection.auth.getState().status).toBe("valid");
    expect(browser.location.href).toBe("http://localhost/app/app-b/#/?view=me");
    expect(replacement).toHaveBeenLastCalledWith(browser.history.state, "", "http://localhost/app/app-b/#/?view=me");
  });

  it("connects a site with derived bootstrap and callback paths", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const sdk = loadSdk(browser);
    const fetcher = async (path: string) => {
      expect(path).toBe("/api/site-b/userver/auth-bootstrap");
      return {
        ok: true,
        async json() {
          return {
            isf: false,
            data: {
              websiteId: 103,
              userverOrigin: "http://localhost:9999",
              trackPath: "/api/site-b/userver/track",
            },
          };
        },
      };
    };

    const connection = await sdk.connect({
      site: "site-b",
      appBasePath: "/app/site-b",
      afterLogin: "/app/site-b/i",
      fetch: fetcher,
    });

    expect(connection.bootstrap.websiteId).toBe(103);
    expect(connection.auth.getState().status).toBe("unauthenticated");
    expect(connection.auth.login()).toContain(
      "redirect=http%3A%2F%2Flocalhost%2Fapp%2Fsite-b%2F%3Fredirect%3D%252Fapp%252Fsite-b%252Fi",
    );
  });

  it("tracks behavior through the same-origin site proxy", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const sdk = loadSdk(browser);
    const fetcher = vi.fn(async (path: string, init?: RequestInit) => {
      if (path === "/api/site-b/userver/auth-bootstrap") {
        return new Response(JSON.stringify({
          isf: false,
          data: {
            websiteId: 103,
            userverOrigin: "http://localhost:9999",
            trackPath: "/api/site-b/userver/track",
          },
        }), { headers: { "Content-Type": "application/json" } });
      }
      expect(path).toBe("/api/site-b/userver/track");
      expect(init).toMatchObject({
        method: "POST",
        keepalive: true,
        body: JSON.stringify({ key: "button.signup.click" }),
      });
      expect(new Headers(init?.headers).get("Content-Type")).toBe("application/json");
      return new Response(JSON.stringify({ isf: false, code: "1" }), {
        headers: { "Content-Type": "application/json" },
      });
    });
    const connection = await sdk.connect({
      site: "site-b",
      appBasePath: "/app/site-b",
      fetch: fetcher,
    });

    await expect(connection.track("button.signup.click")).resolves.toBeUndefined();
    expect(fetcher).toHaveBeenCalledTimes(2);
  });

  it("builds a site-scoped account center link that returns to the host app", () => {
    const browser = createBrowser("http://localhost/app/site-b/i");
    const auth = loadFactory(browser)(config(103));

    const accountUrl = new URL(auth.buildAccountLink("/app/site-b/i"));

    expect(accountUrl.origin).toBe("http://localhost:9999");
    expect(accountUrl.pathname).toBe("/login");
    expect(accountUrl.searchParams.get("id")).toBe("103");
    expect(accountUrl.searchParams.get("redirect")).toBe("http://localhost/app/site-b/i");
    expect(accountUrl.searchParams.get("view")).toBe("home");
    expect([...accountUrl.searchParams.keys()].sort()).toEqual(["id", "redirect", "view"]);
  });

  it("builds a site-scoped wallet link", () => {
    const browser = createBrowser("http://localhost/app/site-c/");
    const auth = loadFactory(browser)(config(12));

    const walletUrl = new URL(auth.buildWalletLink("/app/site-c/"));

    expect(walletUrl.searchParams.get("id")).toBe("12");
    expect(walletUrl.searchParams.get("redirect")).toBe("http://localhost/app/site-c/");
    expect(walletUrl.searchParams.get("view")).toBe("wallet");
  });

  it("cleans callback credentials when redirect validation fails", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-b-user",
    });
    const browser = createBrowser(
      `http://localhost/app/site-b/?access_token=${token}&redirect=${encodeURIComponent("https://example.com/")}`,
    );
    const sdk = loadSdk(browser);

    await expect(
      sdk.connect({
        site: "site-b",
        appBasePath: "/app/site-b",
        fetch: async () => ({
          ok: true,
          async json() {
            return {
              isf: false,
              data: {
                websiteId: 103,
                userverOrigin: "http://localhost:9999",
                trackPath: "/api/site-b/userver/track",
              },
            };
          },
        }),
      }),
    ).rejects.toThrow("callback redirect does not belong to /app/site-b");
    expect(browser.location.href).toBe("http://localhost/app/site-b/");
  });

  it("isolates storage by site and always reads current storage", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-b-user",
    });
    const info = base64Url(
      JSON.stringify({ accessId: "site-b-user", nickname: "Example" }),
    );
    const browser = createBrowser(
      `http://localhost/app/site-b/?access_token=${token}&user_info=${info}`,
    );
    const factory = loadFactory(browser);
    const siteB = factory(config(2));
    const siteA = factory(config(1));

    const callback = await siteB.handleCallback();

    expect(callback.redirect).toBeNull();
    expect(siteB.getState().status).toBe("valid");
    expect(siteB.getUserInfo()?.nickname).toBe("Example");
    expect(siteA.getState().status).toBe("unauthenticated");
    browser.localStorage.setItem("userver:2:access_token", "externally-updated");
    expect(siteB.getState().status).toBe("invalid");
  });

  it("returns callback navigation to the host application", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3600,
      accessId: "site-b-user",
    });
    const redirect = "http://localhost/app/site-b/i";
    const browser = createBrowser(
      `http://localhost/app/site-b/?access_token=${token}&redirect=${encodeURIComponent(redirect)}`,
    );
    const auth = loadFactory(browser)(config(2));

    const result = await auth.handleCallback();

    expect(result).toMatchObject({ handled: true, redirect });
    expect(result.cleanUrl).toBe("http://localhost/app/site-b/");
    expect(browser.location.href).toContain("access_token=");
  });

  it("clears only the current site when Userver returns a logout callback", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3600,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/i?ref=dashboard&logout=1");
    browser.localStorage.setItem("userver:103:access_token", token);
    browser.localStorage.setItem("userver:103:info", JSON.stringify({ accessId: "site-b-user" }));
    browser.localStorage.setItem("userver:1:access_token", "site-a-token");
    const auth = loadFactory(browser)(config(103));

    const result = await auth.handleCallback();

    expect(result).toMatchObject({
      handled: true,
      redirect: null,
      cleanUrl: "http://localhost/app/site-b/i?ref=dashboard",
    });
    expect(auth.getState().status).toBe("unauthenticated");
    expect(browser.localStorage.getItem("userver:103:info")).toBeNull();
    expect(browser.localStorage.getItem("userver:1:access_token")).toBe("site-a-token");
  });

  it("clears the site when notification detachment fails during a logout callback", async () => {
    const browser = createBrowser("http://localhost/app/site-b/i?logout=1");
    const token = jwt({ accessId: "site-b-user", exp: Math.floor(Date.now() / 1000) + 3600 });
    browser.localStorage.setItem("userver:103:access_token", token);
    const reportError = vi.fn();
    Object.assign(browser, { reportError, web_shell: { jiguang: {
      getState: async () => ({ installationId: "install" }),
    } } });
    const fetcher = vi.fn(async () => Response.json({ msg: "Device binding failed" }, { status: 401 }));
    const auth = loadFactory(browser)({
      ...config(103), notificationDevicePath: "/api/site-b/userver/notification/device",
      notificationApplication: "android", notificationChannels: ["frontend"], fetch: fetcher,
    });

    expect(await auth.handleCallback()).toMatchObject({ handled: true });
    expect(browser.localStorage.getItem("userver:103:access_token")).toBeNull();
    expect(fetcher).toHaveBeenCalledWith(expect.any(String), expect.objectContaining({ method: "DELETE" }));
    expect(reportError).toHaveBeenCalledWith(expect.objectContaining({ message: "Device binding failed" }));
  });

  it("does not read legacy unscoped credentials", () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("access_token", "legacy");
    const auth = loadFactory(browser)(config(2));

    expect(auth.getState().status).toBe("unauthenticated");
  });

  it("accepts a renewed access token from an IResponse attachment without consuming the response", async () => {
    const current = jwt({
      exp: Math.floor(Date.now() / 1000) + 60,
      accessId: "site-b-user",
    });
    const renewed = jwt({
      exp: Math.floor(Date.now() / 1000) + 48 * 60 * 60,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", current);
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(JSON.stringify({
        isf: false,
        data: { value: "unchanged" },
        att: [{ type: "ACCESS_TOKEN", value: renewed }],
      }), {
        headers: { "Content-Type": "application/json" },
      }),
    });

    const response = await auth.fetch("/api/example");

    expect(browser.localStorage.getItem("userver:2:access_token")).toBe(renewed);
    await expect(response.json()).resolves.toMatchObject({
      data: { value: "unchanged" },
    });
  });

  it("does not replace a newer access token with an older concurrent response", async () => {
    const newer = jwt({
      exp: Math.floor(Date.now() / 1000) + 48 * 60 * 60,
      accessId: "site-b-user",
    });
    const older = jwt({
      exp: Math.floor(Date.now() / 1000) + 47 * 60 * 60,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", newer);
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(JSON.stringify({
        isf: false,
        att: [{ type: "ACCESS_TOKEN", value: older }],
      }), {
        headers: { "Content-Type": "application/json" },
      }),
    });

    await auth.fetch("/api/example");

    expect(browser.localStorage.getItem("userver:2:access_token")).toBe(newer);
  });

  it("emits response events from authenticated requests without consuming the response", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", token);
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(JSON.stringify({
        isf: false,
        data: { value: "unchanged" },
        att: [
          { type: "EVENT", value: "membership-updated" },
          { type: "EVENT", value: "notification-created" },
        ],
      }), {
        headers: { "Content-Type": "application/json" },
      }),
    });
    const events: unknown[] = [];
    const unsubscribe = auth.on("event", event => events.push(event));

    const response = await auth.fetch("/api/example");

    expect(events).toEqual(["membership-updated", "notification-created"]);
    await expect(response.json()).resolves.toMatchObject({
      data: { value: "unchanged" },
    });
    unsubscribe();
    await auth.fetch("/api/example");
    expect(events).toHaveLength(2);
  });

  it("emits NDJSON response events before yielding the attached line", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", token);
    const encoder = new TextEncoder();
    const firstPart = '{"code":"usage_limit_exceeded","msg":"额度已用完","isf":true,';
    const secondPart = '"att":[{"type":"EVENT","value":"subscription-required"}]}\n';
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(new ReadableStream({
        start(controller) {
          controller.enqueue(encoder.encode(firstPart));
          controller.enqueue(encoder.encode(secondPart));
          controller.close();
        },
      }), {
        headers: { "Content-Type": "application/x-ndjson" },
      }),
    });
    const events: unknown[] = [];
    auth.on("event", event => events.push(event));

    const response = await auth.fetch("/api/site-b/healing/chat");
    const reader = response.body?.getReader();
    const firstRead = await reader?.read();

    expect(new TextDecoder().decode(firstRead?.value)).toBe(firstPart + secondPart);
    expect(events).toEqual(["subscription-required"]);
  });

  it("emits safe NDJSON events for a request that remains anonymous", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const injectedToken = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "injected-user",
    });
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(`${JSON.stringify({
        isf: true,
        att: [
          { type: "ACCESS_TOKEN", value: injectedToken },
          { type: "EVENT", value: "subscription-required" },
        ],
      })}\n`,
        { headers: { "Content-Type": "application/x-ndjson" } },
      ),
    });
    const events: unknown[] = [];
    auth.on("event", event => events.push(event));

    const response = await auth.fetch("/api/site-b/healing/chat");
    await response.text();

    expect(events).toEqual(["subscription-required"]);
    expect(browser.localStorage.getItem("userver:2:access_token")).toBeNull();
  });

  it("suppresses an anonymous stream event after a user signs in", async () => {
    const browser = createBrowser("http://localhost/app/site-b/");
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(
        '{"isf":true,"att":[{"type":"EVENT","value":"subscription-required"}]}\n',
        { headers: { "Content-Type": "application/x-ndjson" } },
      ),
    });
    const events: unknown[] = [];
    auth.on("event", event => events.push(event));

    const response = await auth.fetch("/api/site-b/healing/chat");
    browser.localStorage.setItem("userver:2:access_token", jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "new-user",
    }));
    await response.text();

    expect(events).toEqual([]);
  });

  it("does not fail authenticated requests when an event listener throws", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", token);
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: async () => new Response(JSON.stringify({
        isf: false,
        att: [{ type: "EVENT", value: "membership-updated" }],
      }), {
        headers: { "Content-Type": "application/json" },
      }),
    });
    const events: unknown[] = [];
    auth.on("event", () => {
      throw new Error("listener failed");
    });
    auth.on("event", event => events.push(event));

    await expect(auth.fetch("/api/example")).resolves.toBeInstanceOf(Response);
    expect(events).toEqual(["membership-updated"]);
  });

  it("does not emit a stale users response event after the active user changes", async () => {
    const firstUserToken = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "first-user",
    });
    const secondUserToken = jwt({
      exp: Math.floor(Date.now() / 1000) + 3 * 3600,
      accessId: "second-user",
    });
    let resolveResponse!: (response: Response) => void;
    const browser = createBrowser("http://localhost/app/site-b/");
    browser.localStorage.setItem("userver:2:access_token", firstUserToken);
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: () => new Promise<Response>(resolve => {
        resolveResponse = resolve;
      }),
    });
    const events: unknown[] = [];
    auth.on("event", event => events.push(event));

    const pending = auth.fetch("/api/example");
    await vi.waitFor(() => expect(resolveResponse).toBeTypeOf("function"));
    browser.localStorage.setItem("userver:2:access_token", secondUserToken);
    resolveResponse(new Response(JSON.stringify({
      isf: false,
      att: [{ type: "EVENT", value: "membership-updated" }],
    }), {
      headers: { "Content-Type": "application/json" },
    }));
    await pending;

    expect(events).toEqual([]);
  });

  it("rejects repeated purchases with expired credentials without sending anonymous requests", async () => {
    const expired = jwt({
      exp: Math.floor(Date.now() / 1000) - 60,
      accessId: "site-b-user",
    });
    const browser = createBrowser("http://localhost/app/site-b/i");
    browser.localStorage.setItem("userver:2:access_token", expired);
    const transport = vi.fn();
    const auth = loadFactory(browser)({
      ...config(2),
      fetch: transport,
    });

    await expect(auth.fetch("/api/order", { method: "POST" })).rejects.toMatchObject({ code: "needLogin" });
    await expect(auth.fetch("/api/order", { method: "POST" })).rejects.toMatchObject({ code: "needLogin" });

    expect(transport).not.toHaveBeenCalled();
    expect(browser.localStorage.getItem("userver:2:access_token")).toBe(expired);
    expect(browser.location.href).toContain("http://localhost:9999/login?");
    expect(browser.location.href).toContain(
      "redirect=http%3A%2F%2Flocalhost%2Fapp%2Fsite-b%2Fi",
    );
  });

  function config(websiteId: number) {
    return {
      websiteId,
      userverOrigin: "http://localhost:9999",
      redirect: "http://localhost/app/site-b/?redirect=/app/site-b/i",
    };
  }
});

function loadSdk(browser: ReturnType<typeof createBrowser>) {
  const source = readFileSync(resolve(process.cwd(), "dist/auth.js"), "utf8");
  const evaluate = new Function(
    "window",
    "module",
    `${source}\nreturn {factory: window.createUserverAuth, connect: window.connectUserverAuth}`,
  );
  return evaluate(browser, undefined) as {
    factory: AuthFactory;
    connect: AuthConnector;
  };
}

function loadFactory(browser: ReturnType<typeof createBrowser>): AuthFactory {
  return loadSdk(browser).factory;
}

function createBrowser(href: string) {
  const values = new Map<string, string>();
  values.set("userver:device-identity", JSON.stringify({
    deviceId: "browser-device-id",
    provider: "fingerprintjs",
    providerVersion: "5.2.0",
  }));
  const location = {
    href,
    origin: new URL(href).origin,
    assign(value: string) {
      this.href = value;
    },
    replace(value: string) {
      this.href = value;
    },
  };
  const browser = {
    location,
    localStorage: {
      getItem(key: string) {
        return values.get(key) ?? null;
      },
      setItem(key: string, value: string) {
        values.set(key, value);
      },
      removeItem(key: string) {
        values.delete(key);
      },
    },
    history: {
      state: null,
      replaceState(_state: unknown, _title: string, value: string) {
        location.href = new URL(value, location.origin).toString();
      },
    },
    document: {
      title: "Example",
      currentScript: null as { dataset: Record<string, string> } | null,
    },
    fetch: globalThis.fetch.bind(globalThis),
    addEventListener() {},
    atob(value: string) {
      return Buffer.from(value, "base64").toString("binary");
    },
    createUserverAuth: undefined as AuthFactory | undefined,
    connectUserverAuth: undefined as AuthConnector | undefined,
    createUserverQrCode: undefined as typeof createUserverQrCode | undefined,
    userverAuthReady: undefined as Promise<ReturnType<AuthFactory> | null> | undefined,
    getUserverDeviceIdentity: undefined as (() => Promise<{
      deviceId: string;
      provider: "fingerprintjs";
      providerVersion: string;
    }>) | undefined,
    getUserverDeviceId: undefined as (() => Promise<string>) | undefined,
    userverDeviceReady: undefined as Promise<string> | undefined,
    __userverFetchInstalled: false,
    UserverAuth: undefined,
    UserAuthManager: undefined,
    logout: undefined,
  };
  return browser;
}

function jwt(payload: Record<string, unknown>) {
  return `${base64Url(JSON.stringify({ alg: "HS256", typ: "JWT" }))}.${base64Url(JSON.stringify(payload))}.signature`;
}

function base64Url(value: string) {
  return Buffer.from(value).toString("base64url");
}
