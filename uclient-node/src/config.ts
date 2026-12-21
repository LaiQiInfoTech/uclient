export interface UserverWebsiteCredential {
  id: number;
  uuid: string;
  secret: string;
}

export interface UserverOptions {
  baseUrl: string;
  website?: UserverWebsiteCredential;
  userTokenSecret?: string;
  timeoutMs?: number;
  fetch?: typeof fetch;
  apiwUrl?: string;
  apimUrl?: string;
}

const DEFAULT_TIMEOUT_MS = 30_000;

export class UserverConfig {
  readonly origin: string;
  readonly apiwUrl: string;
  readonly apimUrl: string;
  private readonly credential?: UserverWebsiteCredential;
  readonly userTokenSecret?: string;

  get website(): UserverWebsiteCredential {
    if (!this.credential) throw new Error("Bind a website credential before using site APIs");
    return this.credential;
  }
  readonly timeoutMs: number;
  readonly fetch: typeof fetch;

  constructor(options: UserverOptions) {
    const base = parseHttpUrl(options.baseUrl, "baseUrl");
    if (base.pathname !== "/" || base.search || base.hash) {
      throw new Error("baseUrl must not contain a path, query or hash");
    }
    const website = options.website === undefined ? undefined : normalizeWebsite(options.website);
    const timeoutMs = options.timeoutMs ?? DEFAULT_TIMEOUT_MS;
    if (!Number.isFinite(timeoutMs) || timeoutMs <= 0) {
      throw new Error("timeoutMs must be positive");
    }
    this.origin = base.origin;
    this.apiwUrl = trimTrailingSlash(
      options.apiwUrl ? parseHttpUrl(options.apiwUrl, "apiwUrl").toString() : base.origin + "/apiw",
    );
    this.apimUrl = trimTrailingSlash(
      options.apimUrl ? parseHttpUrl(options.apimUrl, "apimUrl").toString() : base.origin + "/apim",
    );
    this.credential = website;
    this.userTokenSecret = options.userTokenSecret;
    this.timeoutMs = timeoutMs;
    this.fetch = options.fetch ?? globalThis.fetch;
    if (typeof this.fetch !== "function") {
      throw new Error("fetch is required");
    }
  }

  get websiteId(): number {
    return this.website.id;
  }

  authHeaders(): Record<string, string> {
    return { Authorization: "Basic " + Buffer.from(this.website.uuid + ":" + this.website.secret, "utf8").toString("base64") };
  }
}

function normalizeWebsite(website: UserverWebsiteCredential | undefined): UserverWebsiteCredential {
  if (!website || typeof website !== "object") {
    throw new Error("website is required");
  }
  if (!Number.isSafeInteger(website.id) || website.id <= 0) {
    throw new Error("website.id must be a positive integer");
  }
  const uuid = normalizeText(website.uuid);
  const secret = normalizeText(website.secret);
  if (!uuid) {
    throw new Error("website.uuid is required");
  }
  if (!secret) {
    throw new Error("website.secret is required");
  }
  return Object.freeze({ id: website.id, uuid, secret });
}

function parseHttpUrl(value: string, name: string): URL {
  let url: URL;
  try {
    url = new URL(value);
  } catch {
    throw new Error(name + " must be an absolute URL");
  }
  if (url.protocol !== "http:" && url.protocol !== "https:") {
    throw new Error(name + " must use http or https");
  }
  return url;
}

function trimTrailingSlash(value: string): string {
  return value.endsWith("/") ? value.slice(0, -1) : value;
}

function normalizeText(value: string | null | undefined): string | null {
  return typeof value === "string" && value.trim() ? value.trim() : null;
}
