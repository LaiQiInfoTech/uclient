import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { describe, expect, it } from "vitest";
import { connectUserverAuth, createUserverAuth } from "../src/index.js";

type AuthFactory = (config: Record<string, unknown>) => {
  getAccessToken(): string | null;
  getUserInfo(): Record<string, unknown> | null;
  login(options?: { redirect?: string }): string;
  handleCallback(): Promise<{
    handled: boolean;
    redirect: string | null;
    cleanUrl: string | null;
  }>;
};

type AuthConnector = (config: Record<string, unknown>) => Promise<{
  auth: ReturnType<AuthFactory>;
  result: {
    handled: boolean;
    redirect: string | null;
    cleanUrl: string | null;
  };
  bootstrap: { websiteId: number; userverOrigin: string };
}>;

describe("Userver browser auth SDK", () => {
  it("exports the public API from the npm module entry", () => {
    expect(createUserverAuth).toBeTypeOf("function");
    expect(connectUserverAuth).toBeTypeOf("function");
  });

  it("exposes the factory and high-level connector in script mode", () => {
    const browser = createBrowser("http://localhost/app/regen/");

    loadFactory(browser);

    expect(browser.createUserverAuth).toBeTypeOf("function");
    expect(browser.connectUserverAuth).toBeTypeOf("function");
    expect(browser.UserverAuth).toBeUndefined();
    expect(browser.UserAuthManager).toBeUndefined();
    expect(browser.logout).toBeUndefined();
  });

  it("connects a site with derived bootstrap and callback paths", async () => {
    const browser = createBrowser("http://localhost/app/regen/");
    const sdk = loadSdk(browser);
    const fetcher = async (path: string) => {
      expect(path).toBe("/api/regen/userver/auth-bootstrap");
      return {
        ok: true,
        async json() {
          return {
            isf: false,
            data: { websiteId: 103, userverOrigin: "http://localhost:9999" },
          };
        },
      };
    };

    const connection = await sdk.connect({
      site: "regen",
      appBasePath: "/app/regen",
      afterLogin: "/app/regen/my",
      fetch: fetcher,
    });

    expect(connection.bootstrap.websiteId).toBe(103);
    expect(connection.auth.getAccessToken()).toBeNull();
    expect(connection.auth.login()).toContain(
      "redirect=http%3A%2F%2Flocalhost%2Fapp%2Fregen%2F%3Fredirect%3D%252Fapp%252Fregen%252Fmy",
    );
  });

  it("cleans callback credentials when redirect validation fails", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3600,
      accessId: "regen-user",
    });
    const browser = createBrowser(
      `http://localhost/app/regen/?access_token=${token}&redirect=${encodeURIComponent("https://example.com/")}`,
    );
    const sdk = loadSdk(browser);

    await expect(
      sdk.connect({
        site: "regen",
        appBasePath: "/app/regen",
        fetch: async () => ({
          ok: true,
          async json() {
            return {
              isf: false,
              data: {
                websiteId: 103,
                userverOrigin: "http://localhost:9999",
              },
            };
          },
        }),
      }),
    ).rejects.toThrow("callback redirect does not belong to /app/regen");
    expect(browser.location.href).toBe("http://localhost/app/regen/");
  });

  it("isolates storage by site and always reads current storage", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3600,
      accessId: "regen-user",
    });
    const info = base64Url(
      JSON.stringify({ accessId: "regen-user", nickname: "Regen" }),
    );
    const browser = createBrowser(
      `http://localhost/app/regen/?access_token=${token}&user_info=${info}`,
    );
    const factory = loadFactory(browser);
    const regen = factory(config("regen", 2));
    const nfirco = factory(config("nfirco", 1));

    const callback = await regen.handleCallback();

    expect(callback.redirect).toBeNull();
    expect(regen.getAccessToken()).toBe(token);
    expect(regen.getUserInfo()?.nickname).toBe("Regen");
    expect(nfirco.getAccessToken()).toBeNull();
    browser.localStorage.setItem("regen:access_token", "externally-updated");
    expect(regen.getAccessToken()).toBe("externally-updated");
  });

  it("returns callback navigation to the host application", async () => {
    const token = jwt({
      exp: Math.floor(Date.now() / 1000) + 3600,
      accessId: "regen-user",
    });
    const redirect = "http://localhost/app/regen/my";
    const browser = createBrowser(
      `http://localhost/app/regen/?access_token=${token}&redirect=${encodeURIComponent(redirect)}`,
    );
    const auth = loadFactory(browser)(config("regen", 2));

    const result = await auth.handleCallback();

    expect(result).toMatchObject({ handled: true, redirect });
    expect(result.cleanUrl).toBe("http://localhost/app/regen/");
    expect(browser.location.href).toContain("access_token=");
  });

  it("does not read legacy unscoped credentials", () => {
    const browser = createBrowser("http://localhost/app/regen/");
    browser.localStorage.setItem("access_token", "legacy");
    const auth = loadFactory(browser)(config("regen", 2));

    expect(auth.getAccessToken()).toBeNull();
  });

  function config(storagePrefix: string, websiteId: number) {
    return {
      websiteId,
      userverOrigin: "http://localhost:9999",
      storagePrefix,
      redirect: "http://localhost/app/regen/?redirect=/app/regen/my",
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
    document: { title: "Regen" },
    addEventListener() {},
    atob(value: string) {
      return Buffer.from(value, "base64").toString("binary");
    },
    createUserverAuth: undefined as AuthFactory | undefined,
    connectUserverAuth: undefined as AuthConnector | undefined,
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
