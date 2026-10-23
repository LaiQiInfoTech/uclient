import { readFile } from "node:fs/promises";
import { createServer } from "node:http";
import type { IncomingMessage, Server, ServerResponse } from "node:http";
import type { AddressInfo } from "node:net";
import { pathToFileURL } from "node:url";

import { Userver } from "@w0fv1/uclient";

import type { GuestbookConfig } from "./config.ts";
import { loadConfig } from "./config.ts";
import { Guestbook, GuestbookError } from "./guestbook.ts";
import { createSessionCodec, readCookie, SESSION_COOKIE } from "./session.ts";

const STATIC_FILES: Record<string, { file: string; type: string }> = {
  "/": { file: "index.html", type: "text/html; charset=utf-8" },
  "/index.html": { file: "index.html", type: "text/html; charset=utf-8" },
  "/app.js": { file: "app.js", type: "text/javascript; charset=utf-8" },
  "/styles.css": { file: "styles.css", type: "text/css; charset=utf-8" },
};

const IMAGE_TYPES = new Set(["image/png", "image/jpeg", "image/gif", "image/webp"]);

const publicRoot = new URL("../public/", import.meta.url);

export interface RunningGuestbook {
  url: string;
  guestbook: Guestbook;
  close(): Promise<void>;
}

export async function startGuestbookServer(config: GuestbookConfig): Promise<RunningGuestbook> {
  const userver = new Userver(config.userver);
  const guestbook = new Guestbook(userver, config.sectionName, config.notifyEmail);
  const sessions = createSessionCodec(config.sessionSecret, config.sessionTtlMs);
  const userverOrigin = new URL(config.userver.baseUrl);
  const secureCookies = userverOrigin.protocol === "https:";
  const fileOrigin = secureCookies ? null : userverOrigin.origin;

  await guestbook.ensureSection();

  const server = createServer((request, response) => {
    handle(request, response).catch((error: unknown) => {
      if (error instanceof GuestbookError) {
        sendJson(response, error.status, { error: error.message });
        return;
      }
      console.error("[guestbook] 未处理的请求错误", error);
      sendJson(response, 500, { error: "服务器内部错误" });
    });
  });

  async function handle(request: IncomingMessage, response: ServerResponse): Promise<void> {
    const url = new URL(request.url ?? "/", "http://guestbook.local");
    setSecurityHeaders(response, fileOrigin);
    if (!url.pathname.startsWith("/api/")) {
      await serveStatic(url.pathname, response);
      return;
    }
    await route(request, response, url);
  }

  async function route(request: IncomingMessage, response: ServerResponse, url: URL): Promise<void> {
    const method = request.method ?? "GET";
    const pathname = url.pathname;

    if (method === "GET" && pathname === "/api/session") {
      const session = sessions.decode(readCookie(request.headers.cookie, SESSION_COOKIE));
      if (!session) {
        sendJson(response, 200, { authenticated: false, user: null });
        return;
      }
      try {
        const user = await guestbook.userInfo(session.accessId);
        sendJson(response, 200, { authenticated: true, user });
      } catch {
        response.setHeader("Set-Cookie", sessions.clearCookie(secureCookies));
        sendJson(response, 200, { authenticated: false, user: null });
      }
      return;
    }

    if (method === "POST" && pathname === "/api/register") {
      const body = await readJson(request);
      const result = await guestbook.register({
        username: stringField(body, "username"),
        password: stringField(body, "password"),
        nickname: optionalStringField(body, "nickname"),
        email: optionalStringField(body, "email"),
      });
      persistSession(response, result.user.accessId);
      sendJson(response, 201, { user: result.user });
      return;
    }

    if (method === "POST" && pathname === "/api/login") {
      const body = await readJson(request);
      const result = await guestbook.login(stringField(body, "account"), stringField(body, "password"));
      persistSession(response, result.user.accessId);
      sendJson(response, 200, { user: result.user });
      return;
    }

    if (method === "POST" && pathname === "/api/logout") {
      response.setHeader("Set-Cookie", sessions.clearCookie(secureCookies));
      sendJson(response, 200, { ok: true });
      return;
    }

    if (method === "GET" && pathname === "/api/messages") {
      const page = integerParam(url, "page", 0, 0, 10_000);
      const size = integerParam(url, "size", 20, 1, 50);
      const result = await guestbook.list(page, size);
      sendJson(response, 200, result);
      return;
    }

    if (method === "POST" && pathname === "/api/messages") {
      const session = requireSession(request);
      const body = await readJson(request);
      const thread = await guestbook.create(session.accessId, {
        title: optionalStringField(body, "title"),
        content: stringField(body, "content"),
      });
      sendJson(response, 201, { thread });
      return;
    }

    if (method === "POST" && pathname === "/api/upload") {
      const session = requireSession(request);
      const contentType = (request.headers["content-type"] ?? "").split(";")[0]?.trim().toLowerCase() ?? "";
      if (!IMAGE_TYPES.has(contentType)) {
        throw new GuestbookError(415, "只支持 PNG、JPEG、GIF 或 WebP 图片");
      }
      const bytes = await readBinary(request, 8 * 1024 * 1024);
      if (bytes.length === 0) {
        throw new GuestbookError(400, "图片内容为空");
      }
      const filename = sanitizeFilename(url.searchParams.get("filename")) ?? "image";
      const upload = await guestbook.upload(session.accessId, bytes, contentType, filename);
      sendJson(response, 201, upload);
      return;
    }

    const threadMatch = /^\/api\/messages\/([0-9a-fA-F-]{36})$/.exec(pathname);
    if (method === "GET" && threadMatch) {
      const session = sessions.decode(readCookie(request.headers.cookie, SESSION_COOKIE));
      const detail = await guestbook.detail(threadMatch[1] as string, session?.accessId ?? null);
      sendJson(response, 200, detail);
      return;
    }

    const replyMatch = /^\/api\/messages\/([0-9a-fA-F-]{36})\/replies$/.exec(pathname);
    if (method === "POST" && replyMatch) {
      const session = requireSession(request);
      const body = await readJson(request);
      const message = await guestbook.reply(session.accessId, replyMatch[1] as string, {
        content: stringField(body, "content"),
        imageIds: numberArrayField(body, "imageIds"),
      });
      sendJson(response, 201, { message });
      return;
    }

    const likeMatch = /^\/api\/messages\/([0-9a-fA-F-]{36})\/likes$/.exec(pathname);
    if (method === "POST" && likeMatch) {
      const session = requireSession(request);
      const body = await readJson(request);
      const state = await guestbook.setLike(
        session.accessId,
        likeMatch[1] as string,
        stringField(body, "messageUuid"),
        booleanField(body, "liked"),
      );
      sendJson(response, 200, state);
      return;
    }

    sendJson(response, 404, { error: "接口不存在" });
  }

  function requireSession(request: IncomingMessage) {
    const session = sessions.decode(readCookie(request.headers.cookie, SESSION_COOKIE));
    if (!session) {
      throw new GuestbookError(401, "请先登录");
    }
    return session;
  }

  function persistSession(response: ServerResponse, accessId: string): void {
    const value = sessions.encode({ accessId, issuedAt: Date.now() });
    response.setHeader("Set-Cookie", sessions.cookie(value, secureCookies));
  }

  await listen(server, config.host, config.port);
  const address = server.address() as AddressInfo;

  return {
    url: "http://" + config.host + ":" + address.port,
    guestbook,
    close: () => close(server),
  };
}

async function serveStatic(pathname: string, response: ServerResponse): Promise<void> {
  const asset = STATIC_FILES[pathname];
  if (!asset) {
    setTextResponse(response, 404, "text/plain; charset=utf-8", "Not Found");
    return;
  }
  const content = await readFile(new URL(asset.file, publicRoot));
  setTextResponse(response, 200, asset.type, content);
}

function setSecurityHeaders(response: ServerResponse, fileOrigin: string | null): void {
  const imageSources = ["'self'", "https:", "data:", ...(fileOrigin ? [fileOrigin] : [])].join(" ");
  response.setHeader("X-Content-Type-Options", "nosniff");
  response.setHeader("Referrer-Policy", "no-referrer");
  response.setHeader(
    "Content-Security-Policy",
    "default-src 'self'; img-src " +
      imageSources +
      "; style-src 'self'; script-src 'self'; connect-src 'self'",
  );
}

function setTextResponse(response: ServerResponse, status: number, type: string, body: string | Buffer): void {
  response.writeHead(status, { "Content-Type": type, "Cache-Control": "no-store" });
  response.end(body);
}

function sendJson(response: ServerResponse, status: number, body: unknown): void {
  if (response.headersSent) {
    return;
  }
  response.writeHead(status, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" });
  response.end(JSON.stringify(body));
}

async function readJson(request: IncomingMessage): Promise<Record<string, unknown>> {
  const bytes = await readBinary(request, 64 * 1024);
  if (bytes.length === 0) {
    return {};
  }
  let value: unknown;
  try {
    value = JSON.parse(bytes.toString("utf8"));
  } catch {
    throw new GuestbookError(400, "请求格式错误");
  }
  if (!value || typeof value !== "object" || Array.isArray(value)) {
    throw new GuestbookError(400, "请求格式错误");
  }
  return value as Record<string, unknown>;
}

function readBinary(request: IncomingMessage, limit: number): Promise<Buffer> {
  return new Promise((resolve, reject) => {
    const chunks: Buffer[] = [];
    let size = 0;
    request.on("data", (chunk: Buffer) => {
      size += chunk.length;
      if (size > limit) {
        reject(new GuestbookError(413, "请求内容过大"));
        request.destroy();
        return;
      }
      chunks.push(chunk);
    });
    request.on("end", () => resolve(Buffer.concat(chunks)));
    request.on("error", reject);
  });
}

function stringField(body: Record<string, unknown>, name: string): string {
  const value = body[name];
  return typeof value === "string" ? value : "";
}

function optionalStringField(body: Record<string, unknown>, name: string): string | undefined {
  const value = body[name];
  return typeof value === "string" ? value : undefined;
}

function numberArrayField(body: Record<string, unknown>, name: string): number[] | undefined {
  const value = body[name];
  if (!Array.isArray(value)) {
    return undefined;
  }
  const numbers = value.filter((item): item is number => Number.isSafeInteger(item) && item > 0);
  return numbers.length === value.length ? numbers : undefined;
}

function booleanField(body: Record<string, unknown>, name: string): boolean {
  return body[name] === true;
}

function integerParam(url: URL, name: string, fallback: number, min: number, max: number): number {
  const raw = url.searchParams.get(name);
  if (raw === null) {
    return fallback;
  }
  const value = Number(raw);
  if (!Number.isSafeInteger(value)) {
    throw new GuestbookError(400, name + " 必须是整数");
  }
  return Math.min(max, Math.max(min, value));
}

function sanitizeFilename(value: string | null): string | null {
  if (!value) {
    return null;
  }
  const name = value.split(/[\\/]/).pop()?.trim();
  return name ? name.slice(0, 200) : null;
}

function listen(server: Server, host: string, port: number): Promise<void> {
  return new Promise((resolve, reject) => {
    server.once("error", reject);
    server.listen(port, host, () => resolve());
  });
}

function close(server: Server): Promise<void> {
  return new Promise((resolve, reject) => {
    server.close((error) => (error ? reject(error) : resolve()));
  });
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  try {
    const running = await startGuestbookServer(loadConfig());
    console.log("[guestbook] listening on " + running.url);
    const shutdown = () => {
      void running.close().then(() => process.exit(0));
    };
    process.on("SIGINT", shutdown);
    process.on("SIGTERM", shutdown);
  } catch (error) {
    console.error("[guestbook] 启动失败", error instanceof Error ? error.message : error);
    process.exitCode = 1;
  }
}
