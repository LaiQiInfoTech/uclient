import { createHmac, timingSafeEqual } from "node:crypto";

export const SESSION_COOKIE = "guestbook_session";

export interface Session {
  accessId: string;
  issuedAt: number;
}

export interface SessionCodec {
  encode(session: Session): string;
  decode(value: string | null | undefined): Session | null;
  cookie(value: string, secure: boolean): string;
  clearCookie(secure: boolean): string;
}

export function createSessionCodec(
  secret: string,
  ttlMs: number,
  now: () => number = Date.now,
): SessionCodec {
  const key = secret;

  function signature(payload: string): string {
    return createHmac("sha256", key).update(payload).digest("base64url");
  }

  function decode(value: string | null | undefined): Session | null {
    if (!value) {
      return null;
    }
    const separator = value.lastIndexOf(".");
    if (separator <= 0) {
      return null;
    }
    const payload = value.slice(0, separator);
    const provided = Buffer.from(value.slice(separator + 1), "base64url");
    const expected = Buffer.from(signature(payload), "base64url");
    if (provided.length !== expected.length || !timingSafeEqual(provided, expected)) {
      return null;
    }
    let session: Session;
    try {
      session = JSON.parse(Buffer.from(payload, "base64url").toString("utf8")) as Session;
    } catch {
      return null;
    }
    if (!session || typeof session.accessId !== "string" || !session.accessId) {
      return null;
    }
    if (!Number.isFinite(session.issuedAt) || now() - session.issuedAt > ttlMs) {
      return null;
    }
    return session;
  }

  return {
    encode(session) {
      const payload = Buffer.from(JSON.stringify(session)).toString("base64url");
      return payload + "." + signature(payload);
    },
    decode,
    cookie(value, secure) {
      return (
        SESSION_COOKIE +
        "=" +
        value +
        "; Path=/; HttpOnly; SameSite=Lax; Max-Age=" +
        Math.floor(ttlMs / 1000) +
        (secure ? "; Secure" : "")
      );
    },
    clearCookie(secure) {
      return SESSION_COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0" + (secure ? "; Secure" : "");
    },
  };
}

export function readCookie(header: string | undefined, name: string): string | null {
  if (!header) {
    return null;
  }
  for (const part of header.split(";")) {
    const separator = part.indexOf("=");
    if (separator < 0) {
      continue;
    }
    if (part.slice(0, separator).trim() === name) {
      return part.slice(separator + 1).trim();
    }
  }
  return null;
}
