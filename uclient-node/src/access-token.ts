import { createHmac, timingSafeEqual } from "node:crypto";

import { AuthStatus, Role } from "./types/enums.js";
import type { AccessAuth } from "./types/user.js";

export type AccessResult = "PASS" | "NEED_LOGIN" | "ACCESS_DENIED" | "EXPIRED" | "INVALID";

export interface VerifyAccessTokenOptions {
  secret: string;
  audience: string;
  now?: number;
}

interface JwtPayload {
  aud?: string | string[];
  exp?: number;
  accessId?: unknown;
  roles?: unknown;
}

const ROLES: readonly string[] = Object.values(Role);

export function userverTokenAudience(websiteUuid: string): string {
  const value = websiteUuid?.trim();
  if (!value) {
    throw new Error("websiteUuid is required");
  }
  return "userver:website:" + value;
}

export function verifyAccessToken(token: string, options: VerifyAccessTokenOptions): AccessAuth {
  const secret = options.secret?.trim();
  if (!secret) {
    throw new Error("secret is required");
  }
  const audience = options.audience?.trim();
  if (!audience) {
    throw new Error("audience is required");
  }
  const invalid: AccessAuth = {
    accessId: "",
    roles: [Role.ANONYMOUS],
    status: AuthStatus.INVALID,
  };
  const parts = typeof token === "string" ? token.split(".") : [];
  if (parts.length !== 3) {
    return invalid;
  }
  const [header, payload, signature] = parts as [string, string, string];
  const decoded = decodeJwt(header, payload);
  if (!decoded) {
    return invalid;
  }
  const expected = createHmac("sha256", secret).update(header + "." + payload).digest();
  const actual = Buffer.from(signature, "base64url");
  if (actual.length !== expected.length || !timingSafeEqual(actual, expected)) {
    return invalid;
  }
  if (!matchesAudience(decoded.payload.aud, audience)) {
    return invalid;
  }
  const accessId = typeof decoded.payload.accessId === "string" ? decoded.payload.accessId : "";
  const roles = normalizeRoles(decoded.payload.roles);
  const expiresAt = typeof decoded.payload.exp === "number" ? new Date(decoded.payload.exp * 1000).toISOString() : null;
  const expired =
    typeof decoded.payload.exp === "number" && decoded.payload.exp * 1000 <= (options.now ?? Date.now());
  return {
    accessId,
    roles,
    status: expired ? AuthStatus.EXPIRED : AuthStatus.NORMAL,
    expiresAt,
  };
}

export function authorizeAccess(auth: AccessAuth | null, requiredRole: Role): AccessResult {
  if (!auth || !requiredRole) {
    return "INVALID";
  }
  if (auth.status === AuthStatus.EXPIRED) {
    return "EXPIRED";
  }
  if (auth.status === AuthStatus.INVALID) {
    return "INVALID";
  }
  if (requiredRole === Role.ANONYMOUS) {
    return "PASS";
  }
  if (auth.roles.includes(Role.ANONYMOUS)) {
    return "NEED_LOGIN";
  }
  if (!auth.roles.some((role) => grants(role, requiredRole))) {
    return "ACCESS_DENIED";
  }
  return "PASS";
}

function grants(role: Role, required: Role): boolean {
  return role === required || (role === Role.ADMIN && required === Role.USER);
}

function decodeJwt(header: string, payload: string): { payload: JwtPayload } | null {
  try {
    const parsedHeader = JSON.parse(Buffer.from(header, "base64url").toString("utf8"));
    const parsedPayload = JSON.parse(Buffer.from(payload, "base64url").toString("utf8"));
    if (!parsedHeader || parsedHeader.alg !== "HS256") {
      return null;
    }
    if (!parsedPayload || typeof parsedPayload !== "object") {
      return null;
    }
    return { payload: parsedPayload as JwtPayload };
  } catch {
    return null;
  }
}

function matchesAudience(audience: string | string[] | undefined, expected: string): boolean {
  if (typeof audience === "string") {
    return audience === expected;
  }
  return Array.isArray(audience) && audience.includes(expected);
}

function normalizeRoles(roles: unknown): Role[] {
  if (!Array.isArray(roles)) {
    return [Role.ANONYMOUS];
  }
  const values = roles.filter((role): role is Role => typeof role === "string" && ROLES.includes(role));
  return values.length > 0 ? values : [Role.ANONYMOUS];
}
