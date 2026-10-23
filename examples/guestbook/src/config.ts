import type { UserverOptions } from "@w0fv1/uclient";

export interface GuestbookConfig {
  host: string;
  port: number;
  userver: UserverOptions;
  sessionSecret: string;
  sectionName: string;
  notifyEmail: string | null;
  sessionTtlMs: number;
}

const DEFAULT_PORT = 3000;
const DEFAULT_SECTION = "留言板";
const SESSION_TTL_MS = 7 * 24 * 60 * 60 * 1000;

export function loadConfig(env: NodeJS.ProcessEnv = process.env): GuestbookConfig {
  const baseUrl = required(env, "USERVER_BASE_URL");
  const websiteId = Number(required(env, "USERVER_WEBSITE_ID"));
  if (!Number.isSafeInteger(websiteId) || websiteId <= 0) {
    throw new Error("USERVER_WEBSITE_ID must be a positive integer");
  }
  const sessionSecret = required(env, "SESSION_SECRET");
  if (sessionSecret.length < 16) {
    throw new Error("SESSION_SECRET must be at least 16 characters");
  }
  const port = env.PORT ? Number(env.PORT) : DEFAULT_PORT;
  if (!Number.isSafeInteger(port) || port < 0 || port > 65535) {
    throw new Error("PORT must be a valid port");
  }
  return {
    host: env.HOST?.trim() || "127.0.0.1",
    port,
    userver: {
      baseUrl,
      website: {
        id: websiteId,
        uuid: required(env, "USERVER_WEBSITE_UUID"),
        secret: required(env, "USERVER_WEBSITE_SECRET"),
      },
      timeoutMs: env.USERVER_TIMEOUT_MS ? Number(env.USERVER_TIMEOUT_MS) : undefined,
    },
    sessionSecret,
    sectionName: env.GUESTBOOK_SECTION?.trim() || DEFAULT_SECTION,
    notifyEmail: env.GUESTBOOK_NOTIFY_EMAIL?.trim() || null,
    sessionTtlMs: SESSION_TTL_MS,
  };
}

function required(env: NodeJS.ProcessEnv, name: string): string {
  const value = env[name]?.trim();
  if (!value) {
    throw new Error(name + " is required");
  }
  return value;
}
