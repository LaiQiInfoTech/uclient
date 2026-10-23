import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { startGuestbookServer } from "../src/server.ts";
import type { RunningGuestbook } from "../src/server.ts";
import { startFakeUserver } from "./fake-userver.ts";
import type { FakeUserver } from "./fake-userver.ts";

interface ApiResponse {
  status: number;
  json: Record<string, unknown> | null;
  cookie: string | null;
}

let userver: FakeUserver;
let app: RunningGuestbook;

beforeEach(async () => {
  userver = await startFakeUserver();
  app = await startGuestbookServer({
    host: "127.0.0.1",
    port: 0,
    userver: {
      baseUrl: userver.origin,
      website: { id: 7, uuid: "site-uuid", secret: "site-secret" },
    },
    sessionSecret: "test-session-secret-1234",
    sectionName: "留言板",
    notifyEmail: "owner@example.com",
    sessionTtlMs: 3600_000,
  });
});

afterEach(async () => {
  await app.close();
  await userver.close();
});

async function call(
  path: string,
  options: { method?: string; body?: unknown; cookie?: string | null; contentType?: string } = {},
): Promise<ApiResponse> {
  const headers: Record<string, string> = {};
  let body: RequestInit["body"] | undefined;
  if (options.body !== undefined) {
    if (options.contentType) {
      headers["Content-Type"] = options.contentType;
      body = options.body as RequestInit["body"];
    } else {
      headers["Content-Type"] = "application/json";
      body = JSON.stringify(options.body);
    }
  }
  if (options.cookie) {
    headers.Cookie = options.cookie;
  }
  const response = await fetch(app.url + path, { method: options.method ?? "GET", headers, body });
  const cookies = response.headers.getSetCookie?.() ?? [];
  const json = (await response.json().catch(() => null)) as Record<string, unknown> | null;
  return {
    status: response.status,
    json,
    cookie: cookies[0]?.split(";")[0] ?? null,
  };
}

async function register(username: string, password = "secret123"): Promise<string> {
  const response = await call("/api/register", {
    method: "POST",
    body: { username, password, nickname: username.toUpperCase() },
  });
  expect(response.status).toBe(201);
  return response.cookie as string;
}

async function createThread(cookie: string, title: string, content: string): Promise<string> {
  const response = await call("/api/messages", {
    method: "POST",
    body: { title, content },
    cookie,
  });
  expect(response.status).toBe(201);
  return (response.json?.thread as { uuid: string }).uuid;
}

describe("guestbook", () => {
  it("registers a user, creates a message and notifies by mail", async () => {
    const cookie = await register("alice");

    const response = await call("/api/messages", {
      method: "POST",
      body: { title: "你好", content: "第一条留言" },
      cookie,
    });

    expect(response.status).toBe(201);
    const thread = response.json?.thread as { uuid: string; title: string; authorName: string };
    expect(thread.title).toBe("你好");
    expect(thread.authorName).toBe("ALICE");
    expect(userver.state.sections).toHaveLength(1);
    expect(userver.state.sections[0]?.name).toBe("留言板");
    expect([...userver.state.threads.values()]).toHaveLength(1);
    expect(userver.state.threads.get(thread.uuid)).toBeDefined();
    expect(userver.state.mails).toHaveLength(1);
    expect(userver.state.mails[0]?.to).toEqual(["owner@example.com"]);
    expect(userver.state.mails[0]?.subject).toContain("你好");
  });

  it("lists messages for anonymous visitors", async () => {
    const cookie = await register("alice");
    await createThread(cookie, "标题", "内容");

    const response = await call("/api/messages");

    expect(response.status).toBe(200);
    const items = response.json?.items as Array<{ title: string; authorName: string; content: string }>;
    expect(items).toHaveLength(1);
    expect(items[0]).toMatchObject({ title: "标题", authorName: "ALICE", content: "内容" });
  });

  it("requires login to publish", async () => {
    const response = await call("/api/messages", {
      method: "POST",
      body: { content: "匿名留言" },
    });

    expect(response.status).toBe(401);
    expect(response.json?.error).toBe("请先登录");
  });

  it("logs in and rejects a wrong password", async () => {
    await register("alice");
    await call("/api/logout", { method: "POST" });

    const failure = await call("/api/login", {
      method: "POST",
      body: { account: "alice", password: "wrong-password" },
    });
    expect(failure.status).toBe(401);

    const success = await call("/api/login", {
      method: "POST",
      body: { account: "alice", password: "secret123" },
    });
    expect(success.status).toBe(200);
    expect(success.cookie).toContain("guestbook_session=");
    expect((success.json?.user as { username: string }).username).toBe("alice");
  });

  it("reports the session user", async () => {
    const anonymous = await call("/api/session");
    expect(anonymous.json).toEqual({ authenticated: false, user: null });

    const cookie = await register("alice");
    const session = await call("/api/session", { cookie });

    expect(session.json).toMatchObject({ authenticated: true, user: { username: "alice", nickname: "ALICE" } });
  });

  it("replies, notifies the author and likes the reply", async () => {
    const alice = await register("alice");
    const bob = await register("bob");
    const threadUuid = await createThread(alice, "求助", "有人知道吗");

    const reply = await call(`/api/messages/${threadUuid}/replies`, {
      method: "POST",
      body: { content: "我知道" },
      cookie: bob,
    });
    expect(reply.status).toBe(201);
    expect(userver.state.notifications).toHaveLength(1);
    expect(userver.state.notifications[0]).toMatchObject({
      accessId: "alice",
      eventId: "guestbook-reply",
      body: "我知道",
    });

    const detail = await call(`/api/messages/${threadUuid}`, { cookie: bob });
    expect(detail.status).toBe(200);
    const messages = detail.json?.messages as Array<{ uuid: string; likedByViewer: boolean; likeCount: number }>;
    expect(messages).toHaveLength(1);
    expect(messages[0]).toMatchObject({ likedByViewer: false, likeCount: 0 });

    const like = await call(`/api/messages/${threadUuid}/likes`, {
      method: "POST",
      body: { messageUuid: messages[0]?.uuid, liked: true },
      cookie: bob,
    });
    expect(like.status).toBe(200);
    expect(like.json).toEqual({ likeCount: 1, liked: true });

    const liked = await call(`/api/messages/${threadUuid}`, { cookie: bob });
    expect((liked.json?.messages as Array<{ likedByViewer: boolean; likeCount: number }>)[0]).toMatchObject({
      likedByViewer: true,
      likeCount: 1,
    });
  });

  it("does not notify the author about their own reply", async () => {
    const alice = await register("alice");
    const threadUuid = await createThread(alice, "自己的", "留言");

    const reply = await call(`/api/messages/${threadUuid}/replies`, {
      method: "POST",
      body: { content: "补充一下" },
      cookie: alice,
    });

    expect(reply.status).toBe(201);
    expect(userver.state.notifications).toHaveLength(0);
  });

  it("uploads an image and attaches it to a reply", async () => {
    const alice = await register("alice");
    const bob = await register("bob");
    const threadUuid = await createThread(alice, "带图", "看看图片");

    const upload = await call("/api/upload?filename=cat.png", {
      method: "POST",
      body: Buffer.from([137, 80, 78, 71]) as unknown as RequestInit["body"],
      contentType: "image/png",
      cookie: bob,
    });
    expect(upload.status).toBe(201);
    const uploaded = upload.json as { id: number; url: string };
    expect(uploaded.id).toBeGreaterThan(0);
    expect(uploaded.url).toContain("/files/");

    const reply = await call(`/api/messages/${threadUuid}/replies`, {
      method: "POST",
      body: { content: "图来了", imageIds: [uploaded.id] },
      cookie: bob,
    });
    expect(reply.status).toBe(201);
    expect((reply.json?.message as { images: Array<{ url: string }> }).images[0]?.url).toContain("/files/");

    const detail = await call(`/api/messages/${threadUuid}`);
    const messages = detail.json?.messages as Array<{ images: Array<{ url: string }> }>;
    expect(messages[0]?.images).toHaveLength(1);
    expect(userver.state.files.get(uploaded.id)?.accessId).toBe("bob");
  });

  it("rejects non-image uploads and empty content", async () => {
    const cookie = await register("alice");

    const upload = await call("/api/upload?filename=a.txt", {
      method: "POST",
      body: "hello" as unknown as RequestInit["body"],
      contentType: "text/plain",
      cookie,
    });
    expect(upload.status).toBe(415);

    const empty = await call("/api/messages", { method: "POST", body: { content: "  " }, cookie });
    expect(empty.status).toBe(400);
    expect(empty.json?.error).toBe("内容不能为空");
  });

  it("returns 404 for an unknown thread", async () => {
    const response = await call("/api/messages/00000000-0000-4000-8000-000000000000");

    expect(response.status).toBe(404);
  });

  it("serves the page shell", async () => {
    const response = await fetch(app.url + "/");

    expect(response.status).toBe(200);
    expect(response.headers.get("content-type")).toContain("text/html");
    expect(await response.text()).toContain("留言板");
    expect(response.headers.get("content-security-policy")).toContain("default-src 'self'");
  });

  it("ignores a forged session cookie", async () => {
    const response = await call("/api/session", { cookie: "guestbook_session=forged.value" });

    expect(response.json).toEqual({ authenticated: false, user: null });
  });
});
