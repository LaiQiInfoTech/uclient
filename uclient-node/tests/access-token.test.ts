import { Userver } from "../src/userver.js";
import { createHmac } from "node:crypto";

import { describe, expect, it } from "vitest";

import { authorizeAccess, userverTokenAudience, verifyAccessToken } from "../src/access-token.js";
import { AuthStatus, Role } from "../src/types/enums.js";

const secret = "user-token-secret";
const audience = userverTokenAudience("site-uuid");

function sign(payload: Record<string, unknown>, signingSecret = secret, algorithm = "HS256"): string {
  const header = Buffer.from(JSON.stringify({ alg: algorithm, typ: "JWT" })).toString("base64url");
  const body = Buffer.from(JSON.stringify(payload)).toString("base64url");
  const signature = createHmac("sha256", signingSecret).update(header + "." + body).digest("base64url");
  return header + "." + body + "." + signature;
}

function payload(overrides: Record<string, unknown> = {}): Record<string, unknown> {
  return {
    aud: audience,
    accessId: "alice",
    roles: ["USER"],
    exp: Math.floor(Date.now() / 1000) + 3600,
    ...overrides,
  };
}

describe("access token verification", () => {
  it("accepts a valid token", () => {
    const claims = payload();
    const expiresAt = new Date((claims.exp as number) * 1000).toISOString();

    const site = new Userver({ baseUrl: "https://example.test", website: { id: 1, uuid: audience.slice("userver:website:".length), secret: "api-key" }, userTokenSecret: secret });
    expect(site.authenticate("Bearer " + sign(claims), Role.USER).accessId).toBe("alice");
    expect(verifyAccessToken(sign(claims), { secret, audience })).toEqual({
      accessId: "alice",
      roles: ["USER"],
      status: AuthStatus.NORMAL,
      expiresAt,
    });
  });

  it("accepts an audience array", () => {
    const auth = verifyAccessToken(sign(payload({ aud: ["other", audience] })), { secret, audience });

    expect(auth.status).toBe(AuthStatus.NORMAL);
  });

  it("rejects a token signed with another secret", () => {
    const auth = verifyAccessToken(sign(payload(), "other"), { secret, audience });

    expect(auth.status).toBe(AuthStatus.INVALID);
    expect(auth.roles).toEqual(["ANONYMOUS"]);
  });

  it("rejects a tampered payload", () => {
    const token = sign(payload());
    const parts = token.split(".");
    const forged = Buffer.from(JSON.stringify(payload({ accessId: "admin" }))).toString("base64url");

    const auth = verifyAccessToken(parts[0] + "." + forged + "." + parts[2], { secret, audience });

    expect(auth.status).toBe(AuthStatus.INVALID);
  });

  it("rejects another audience", () => {
    const auth = verifyAccessToken(sign(payload({ aud: "userver:website:other" })), { secret, audience });

    expect(auth.status).toBe(AuthStatus.INVALID);
  });

  it("rejects an unsupported algorithm", () => {
    const auth = verifyAccessToken(sign(payload(), secret, "none"), { secret, audience });

    expect(auth.status).toBe(AuthStatus.INVALID);
  });

  it("marks an expired token as expired while keeping claims", () => {
    const auth = verifyAccessToken(sign(payload({ exp: 1 })), { secret, audience });

    expect(auth.status).toBe(AuthStatus.EXPIRED);
    expect(auth.accessId).toBe("alice");
    expect(auth.roles).toEqual(["USER"]);
  });

  it("rejects a malformed token", () => {
    expect(verifyAccessToken("not-a-token", { secret, audience }).status).toBe(AuthStatus.INVALID);
  });
});

describe("access authorization", () => {
  it("passes anonymous requirements without login", () => {
    expect(authorizeAccess(null, Role.ANONYMOUS)).toBe("INVALID");
    expect(authorizeAccess({ accessId: "", roles: [Role.ANONYMOUS], status: AuthStatus.NORMAL }, Role.ANONYMOUS)).toBe("PASS");
  });

  it("requires login for anonymous users", () => {
    expect(authorizeAccess({ accessId: "", roles: [Role.ANONYMOUS], status: AuthStatus.NORMAL }, Role.USER)).toBe(
      "NEED_LOGIN",
    );
  });

  it("grants user role to admins", () => {
    expect(authorizeAccess({ accessId: "a", roles: [Role.ADMIN], status: AuthStatus.NORMAL }, Role.USER)).toBe("PASS");
    expect(authorizeAccess({ accessId: "a", roles: [Role.USER], status: AuthStatus.NORMAL }, Role.ADMIN)).toBe(
      "ACCESS_DENIED",
    );
  });

  it("reports expired and invalid tokens", () => {
    expect(authorizeAccess({ accessId: "a", roles: [Role.USER], status: AuthStatus.EXPIRED }, Role.USER)).toBe("EXPIRED");
    expect(authorizeAccess({ accessId: "a", roles: [Role.USER], status: AuthStatus.INVALID }, Role.USER)).toBe("INVALID");
  });
});

describe("token audience", () => {
  it("builds the website audience", () => {
    expect(userverTokenAudience(" site-uuid ")).toBe("userver:website:site-uuid");
  });

  it("rejects an empty website uuid", () => {
    expect(() => userverTokenAudience(" ")).toThrow("websiteUuid is required");
  });
});
