import { createServer } from "node:http";
import type { IncomingMessage, Server, ServerResponse } from "node:http";
import type { AddressInfo } from "node:net";
import { randomUUID } from "node:crypto";

import type {
  UThreadData,
  UThreadMessageData,
  UThreadSectionData,
  UserverUserInfo,
} from "@w0fv1/uclient";

interface FakeUser {
  accessId: string;
  uuid: string;
  username: string;
  password: string;
  nickname: string | null;
  email: string | null;
}

interface FakeFile {
  id: number;
  filename: string;
  originalFilename: string;
  mimeType: string;
  size: number;
  url: string;
  accessId: string | null;
}

export interface FakeMail {
  to: string[];
  subject: string;
  content: string;
}

export interface FakeNotification {
  channel: string;
  accessId: string;
  eventId: string;
  title: string;
  body: string;
  path: string | null;
}

export interface FakeState {
  users: Map<string, FakeUser>;
  sections: UThreadSectionData[];
  threads: Map<string, UThreadData>;
  messages: Map<string, UThreadMessageData[]>;
  likes: Map<string, Set<string>>;
  files: Map<number, FakeFile>;
  mails: FakeMail[];
  notifications: FakeNotification[];
}

export interface FakeUserver {
  origin: string;
  state: FakeState;
  close(): Promise<void>;
}

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

export async function startFakeUserver(port = 0): Promise<FakeUserver> {
  const state: FakeState = {
    users: new Map(),
    sections: [],
    threads: new Map(),
    messages: new Map(),
    likes: new Map(),
    files: new Map(),
    mails: [],
    notifications: [],
  };
  let fileId = 0;
  const uploads = new Map<string, { bytes: Buffer; mimeType: string }>();

  const server = createServer(async (request, response) => {
    const url = new URL(request.url ?? "/", "http://fake-userver");
    const raw = await readBody(request);
    const body = raw.length ? raw.toString("utf8") : "";

    if (request.method === "PUT" && url.pathname.startsWith("/files/")) {
      const filename = decodeURIComponent(url.pathname.slice("/files/".length));
      const record = [...state.files.values()].find((file) => file.filename === filename);
      if (!record) {
        sendEnvelope(response, 404, { code: "-1", msg: "not found", data: null, isf: true });
        return;
      }
      uploads.set(filename, { bytes: raw, mimeType: record.mimeType });
      response.writeHead(200);
      response.end();
      return;
    }

    if (request.method === "GET" && url.pathname.startsWith("/files/")) {
      const filename = decodeURIComponent(url.pathname.slice("/files/".length));
      const stored = uploads.get(filename);
      if (!stored) {
        sendEnvelope(response, 404, { code: "-1", msg: "not found", data: null, isf: true });
        return;
      }
      response.writeHead(200, {
        "Content-Type": stored.mimeType,
        "Content-Length": stored.bytes.length,
      });
      response.end(stored.bytes);
      return;
    }

    if (!url.pathname.startsWith("/apiw/w/7/")) {
      sendEnvelope(response, 404, { code: "-1", msg: "not found", data: null, isf: true });
      return;
    }
    if (
      request.headers["website-uuid"] !== website.uuid ||
      request.headers["website-secret"] !== website.secret
    ) {
      sendEnvelope(response, 200, { code: "S9Nm!", msg: "没有权限访问", data: null, isf: true });
      return;
    }

    const method = request.method ?? "GET";
    const path = url.pathname.slice("/apiw/w/7".length);

    if (method === "POST" && path === "/login") {
      const payload = JSON.parse(body || "{}") as { account?: string; password?: string };
      const user = state.users.get(payload.account ?? "");
      if (!user || user.password !== payload.password) {
        sendEnvelope(response, 200, { code: "-1", msg: "账号或密码错误", data: null, isf: true });
        return;
      }
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: loginData(user), isf: false });
      return;
    }

    if (method === "POST" && path === "/user") {
      const payload = JSON.parse(body || "{}") as {
        username?: string;
        password?: string;
        nickname?: string;
        email?: string;
      };
      const username = payload.username?.trim() ?? "";
      if (!username || !payload.password) {
        sendEnvelope(response, 200, { code: "-1", msg: "用户信息不完整", data: null, isf: true });
        return;
      }
      if (state.users.has(username)) {
        sendEnvelope(response, 200, { code: "-1", msg: "用户名已存在", data: null, isf: true });
        return;
      }
      const user: FakeUser = {
        accessId: username,
        uuid: randomUUID(),
        username,
        password: payload.password,
        nickname: payload.nickname ?? null,
        email: payload.email ?? null,
      };
      state.users.set(username, user);
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: loginData(user), isf: false });
      return;
    }

    const infoMatch = /^\/user\/([^/]+)\/info$/.exec(path);
    if (method === "GET" && infoMatch) {
      const user = state.users.get(decodeURIComponent(infoMatch[1] as string));
      if (!user) {
        sendEnvelope(response, 200, { code: "-1", msg: "没有找到用户资源", data: null, isf: true });
        return;
      }
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: userInfo(user), isf: false });
      return;
    }

    if (path === "/thread/section" && method === "GET") {
      sendEnvelope(response, 200, {
        code: "1",
        msg: "no error",
        data: page(state.sections, 0, 100, "sectionList"),
        isf: false,
      });
      return;
    }

    if (path === "/thread/section" && method === "POST") {
      const payload = JSON.parse(body || "{}") as { name?: string };
      const section: UThreadSectionData = {
        id: state.sections.length + 1,
        uuid: randomUUID(),
        websiteId: website.id,
        name: payload.name ?? "分区",
        sortOrder: state.sections.length,
        accessMode: "PUBLIC",
        managerList: [],
        knownList: [],
        status: "NORMAL",
        createdTime: new Date().toISOString(),
        updatedTime: new Date().toISOString(),
      };
      state.sections.push(section);
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: section, isf: false });
      return;
    }

    if (path === "/thread" && method === "GET") {
      const sectionUuid = url.searchParams.get("sectionUuid");
      const threads = [...state.threads.values()]
        .filter((thread) => !sectionUuid || thread.sectionUuid === sectionUuid)
        .sort((left, right) => (right.lastMessageTime ?? right.createdTime).localeCompare(left.lastMessageTime ?? left.createdTime));
      sendEnvelope(response, 200, {
        code: "1",
        msg: "no error",
        data: page(threads, 0, 20, "threadList"),
        isf: false,
      });
      return;
    }

    if (path === "/thread" && method === "POST") {
      const payload = JSON.parse(body || "{}") as {
        title?: string;
        content?: string;
        accessId?: string;
        sectionUuid?: string;
        status?: string;
      };
      const author = state.users.get(payload.accessId ?? "");
      if (!author) {
        sendEnvelope(response, 200, { code: "-1", msg: "用户不存在", data: null, isf: true });
        return;
      }
      const thread = buildThread({
        title: payload.title ?? "",
        content: payload.content ?? "",
        accessId: author.accessId,
        authorName: displayName(author),
        sectionUuid: payload.sectionUuid ?? null,
        sectionName: state.sections.find((section) => section.uuid === payload.sectionUuid)?.name ?? null,
        status: (payload.status as UThreadData["status"]) ?? "NORMAL",
      });
      state.threads.set(thread.uuid, thread);
      state.messages.set(thread.uuid, []);
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: thread, isf: false });
      return;
    }

    const threadMatch = /^\/thread\/([^/]+)$/.exec(path);
    if (method === "GET" && threadMatch) {
      const thread = state.threads.get(threadMatch[1] as string);
      if (!thread) {
        sendEnvelope(response, 200, { code: "-1", msg: "没有找到主题资源", data: null, isf: true });
        return;
      }
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: thread, isf: false });
      return;
    }

    const messageListMatch = /^\/thread\/([^/]+)\/message$/.exec(path);
    if (messageListMatch && method === "GET") {
      const threadUuid = messageListMatch[1] as string;
      if (!state.threads.has(threadUuid)) {
        sendEnvelope(response, 200, { code: "-1", msg: "没有找到主题资源", data: null, isf: true });
        return;
      }
      const viewer = url.searchParams.get("viewerAccessId");
      const list = (state.messages.get(threadUuid) ?? []).map((message) => ({
        ...message,
        likedByViewer: viewer ? (state.likes.get(message.uuid)?.has(viewer) ?? false) : false,
        likeCount: state.likes.get(message.uuid)?.size ?? 0,
      }));
      sendEnvelope(response, 200, {
        code: "1",
        msg: "no error",
        data: page(list, 0, 50, "messageList"),
        isf: false,
      });
      return;
    }

    if (messageListMatch && method === "POST") {
      const threadUuid = messageListMatch[1] as string;
      const thread = state.threads.get(threadUuid);
      if (!thread) {
        sendEnvelope(response, 200, { code: "-1", msg: "没有找到主题资源", data: null, isf: true });
        return;
      }
      const payload = JSON.parse(body || "{}") as {
        content?: string;
        accessId?: string;
        imageIds?: number[];
      };
      const author = state.users.get(payload.accessId ?? "");
      if (!author) {
        sendEnvelope(response, 200, { code: "-1", msg: "用户不存在", data: null, isf: true });
        return;
      }
      const images = (payload.imageIds ?? [])
        .map((id) => state.files.get(id))
        .filter((file): file is FakeFile => Boolean(file))
        .map((file) => ({
          id: file.id,
          filename: file.filename,
          originalFilename: file.originalFilename,
          mimeType: file.mimeType,
          size: file.size,
          url: file.url,
        }));
      const message: UThreadMessageData = {
        id: (state.messages.get(threadUuid)?.length ?? 0) + 1,
        uuid: randomUUID(),
        websiteId: website.id,
        threadUuid,
        content: payload.content ?? "",
        agentUuid: null,
        files: [],
        images,
        aiteList: [],
        authorAccessId: author.accessId,
        authorName: displayName(author),
        authorAvatar: null,
        likeCount: 0,
        likedByViewer: false,
        status: "NORMAL",
        createdTime: new Date().toISOString(),
        updatedTime: new Date().toISOString(),
      };
      const list = state.messages.get(threadUuid) ?? [];
      list.push(message);
      state.messages.set(threadUuid, list);
      thread.messageCount = list.length;
      thread.lastMessageTime = message.createdTime;
      thread.updatedTime = message.createdTime;
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: message, isf: false });
      return;
    }

    const likeMatch = /^\/thread\/([^/]+)\/message\/([^/]+)\/like$/.exec(path);
    if (likeMatch) {
      const accessId = url.searchParams.get("accessId") ?? "";
      const messageUuid = likeMatch[2] as string;
      const threadUuid = likeMatch[1] as string;
      const message = (state.messages.get(threadUuid) ?? []).find((item) => item.uuid === messageUuid);
      if (!message) {
        sendEnvelope(response, 200, { code: "-1", msg: "没有找到回复资源", data: null, isf: true });
        return;
      }
      const likes = state.likes.get(messageUuid) ?? new Set<string>();
      if (method === "PUT") {
        likes.add(accessId);
      } else {
        likes.delete(accessId);
      }
      state.likes.set(messageUuid, likes);
      sendEnvelope(response, 200, {
        code: "1",
        msg: "no error",
        data: { likeCount: likes.size, liked: method === "PUT" },
        isf: false,
      });
      return;
    }

    if (method === "POST" && path === "/file/upload-url") {
      const payload = JSON.parse(body || "{}") as {
        accessId?: string;
        mimeType?: string;
        originalFilename?: string;
        size?: number;
      };
      fileId += 1;
      const filename = "file-" + fileId;
      const origin = "http://" + request.headers.host;
      const file: FakeFile = {
        id: fileId,
        filename,
        originalFilename: payload.originalFilename ?? filename,
        mimeType: payload.mimeType ?? "application/octet-stream",
        size: payload.size ?? 0,
        url: origin + "/files/" + filename,
        accessId: payload.accessId ?? null,
      };
      state.files.set(file.id, file);
      sendEnvelope(response, 200, {
        code: "1",
        msg: "no error",
        data: {
          id: file.id,
          filename: file.filename,
          originalFilename: file.originalFilename,
          size: file.size,
          uploadUrl: file.url,
          downloadUrl: file.url,
        },
        isf: false,
      });
      return;
    }

    if (method === "POST" && path === "/mail") {
      const payload = JSON.parse(body || "{}") as { to?: string[]; subject?: string; content?: string };
      state.mails.push({ to: payload.to ?? [], subject: payload.subject ?? "", content: payload.content ?? "" });
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: null, isf: false });
      return;
    }

    if (method === "POST" && path === "/notification") {
      const payload = JSON.parse(body || "{}") as FakeNotification;
      state.notifications.push(payload);
      sendEnvelope(response, 200, { code: "1", msg: "no error", data: randomUUID(), isf: false });
      return;
    }

    sendEnvelope(response, 404, { code: "-1", msg: "not found", data: null, isf: true });
  });

  await listen(server, port);
  const address = server.address() as AddressInfo;
  return {
    origin: "http://127.0.0.1:" + address.port,
    state,
    close: () => close(server),
  };
}

function buildThread(input: {
  title: string;
  content: string;
  accessId: string;
  authorName: string;
  sectionUuid: string | null;
  sectionName: string | null;
  status: UThreadData["status"];
}): UThreadData {
  const now = new Date().toISOString();
  return {
    id: Math.floor(Math.random() * 1_000_000),
    uuid: randomUUID(),
    websiteId: website.id,
    sectionUuid: input.sectionUuid,
    sectionName: input.sectionName,
    title: input.title,
    content: input.content,
    aiteList: [],
    authorAccessId: input.accessId,
    authorName: input.authorName,
    authorAvatar: null,
    messageCount: 0,
    lastMessageTime: null,
    pinned: false,
    locked: false,
    kind: "TOPIC",
    memberAccessIds: [],
    accessMode: "PUBLIC",
    allowedAccessIds: null,
    status: input.status,
    createdTime: now,
    updatedTime: now,
  };
}

function page<T>(items: T[], pageNumber: number, size: number, key: string): Record<string, unknown> {
  return {
    [key]: items,
    page: pageNumber,
    size,
    totalElements: items.length,
    totalPages: items.length === 0 ? 0 : Math.ceil(items.length / size),
  };
}

function displayName(user: FakeUser): string {
  return user.nickname || user.username;
}

function userInfo(user: FakeUser): UserverUserInfo {
  return {
    version: 1,
    uuid: user.uuid,
    accessId: user.accessId,
    username: user.username,
    avatar: null,
    nickname: user.nickname,
    gender: null,
    email: user.email,
    phone: null,
  };
}

function loginData(user: FakeUser): unknown {
  return {
    user: userInfo(user),
    token: "token-" + user.accessId,
    expiration: Date.now() + 3600_000,
  };
}

function sendEnvelope(response: ServerResponse, status: number, value: unknown): void {
  response.writeHead(status, { "Content-Type": "application/json; charset=utf-8" });
  response.end(JSON.stringify(value));
}

function readBody(request: IncomingMessage): Promise<Buffer> {
  return new Promise((resolve, reject) => {
    const chunks: Buffer[] = [];
    request.on("data", (chunk: Buffer) => chunks.push(chunk));
    request.on("end", () => resolve(Buffer.concat(chunks)));
    request.on("error", reject);
  });
}

function listen(server: Server, port: number): Promise<void> {
  return new Promise((resolve, reject) => {
    server.once("error", reject);
    server.listen(port, "127.0.0.1", () => resolve());
  });
}

function close(server: Server): Promise<void> {
  return new Promise((resolve, reject) => {
    server.close((error) => (error ? reject(error) : resolve()));
  });
}
