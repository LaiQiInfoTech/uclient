import { randomUUID } from "node:crypto";

import {
  Status,
  UThreadSectionAccessMode,
  type UThreadData,
  type UThreadMessageData,
  type UThreadSectionData,
  type Userver,
  type UserverLoginData,
  type UserverUserInfo,
} from "@w0fv1/uclient";

export interface GuestbookUser {
  accessId: string;
  username: string;
  nickname: string | null;
  avatar: string | null;
}

export interface GuestbookThread {
  uuid: string;
  title: string;
  content: string;
  authorName: string | null;
  authorAccessId: string | null;
  createdTime: string;
  lastMessageTime: string | null;
  messageCount: number;
}

export interface GuestbookMessage {
  uuid: string;
  content: string;
  authorName: string | null;
  authorAccessId: string | null;
  createdTime: string;
  likeCount: number;
  likedByViewer: boolean;
  images: GuestbookImage[];
}

export interface GuestbookImage {
  url: string | null;
  name: string;
}

export interface GuestbookThreadDetail {
  thread: GuestbookThread;
  messages: GuestbookMessage[];
}

export interface GuestbookPage {
  items: GuestbookThread[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface GuestbookUpload {
  id: number;
  url: string | null;
}

export interface LoginResult {
  user: GuestbookUser;
  token: string | null;
}

export class GuestbookError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = "GuestbookError";
    this.status = status;
  }
}

export class Guestbook {
  private readonly userver: Userver;
  private readonly sectionName: string;
  private readonly notifyEmail: string | null;
  private sectionUuid: string | null = null;
  private ensuring: Promise<string> | null = null;

  constructor(userver: Userver, sectionName: string, notifyEmail: string | null) {
    this.userver = userver;
    this.sectionName = sectionName;
    this.notifyEmail = notifyEmail;
  }

  async ensureSection(): Promise<string> {
    if (this.sectionUuid) {
      return this.sectionUuid;
    }
    if (!this.ensuring) {
      this.ensuring = this.resolveSection().finally(() => {
        this.ensuring = null;
      });
    }
    return this.ensuring;
  }

  async list(page: number, size: number): Promise<GuestbookPage> {
    const sectionUuid = await this.ensureSection();
    const result = await this.userver.thread.list({ sectionUuid, page, size });
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    return {
      items: result.data.threadList.map(toThread),
      page: result.data.page,
      size: result.data.size,
      totalElements: result.data.totalElements,
      totalPages: result.data.totalPages,
    };
  }

  async detail(threadUuid: string, viewerAccessId: string | null): Promise<GuestbookThreadDetail> {
    const thread = await this.userver.thread.get(threadUuid);
    if (thread.isf || !thread.data) {
      throw threadFailure(thread);
    }
    const messages = await this.userver.thread.listMessages(threadUuid, {
      viewerAccessId,
      page: 0,
      size: 50,
    });
    if (messages.isf || !messages.data) {
      throw upstream(messages);
    }
    return {
      thread: toThread(thread.data),
      messages: messages.data.messageList.map(toMessage),
    };
  }

  async create(accessId: string, input: { title?: string; content: string }): Promise<GuestbookThread> {
    const content = requireContent(input.content);
    const title = normalizeTitle(input.title) ?? content.slice(0, 40);
    const sectionUuid = await this.ensureSection();
    const result = await this.userver.thread.create({
      title,
      content,
      accessId,
      sectionUuid,
      status: Status.NORMAL,
      idempotencyKey: randomUUID(),
    });
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    const thread = toThread(result.data);
    await this.notifyByMail(thread);
    return thread;
  }

  async reply(accessId: string, threadUuid: string, input: { content: string; imageIds?: number[] }): Promise<GuestbookMessage> {
    const content = requireContent(input.content);
    const thread = await this.userver.thread.get(threadUuid);
    if (thread.isf || !thread.data) {
      throw threadFailure(thread);
    }
    const result = await this.userver.thread.createMessage(threadUuid, {
      content,
      accessId,
      imageIds: input.imageIds ?? [],
      idempotencyKey: randomUUID(),
    });
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    const message = toMessage(result.data);
    await this.notifyAuthor(thread.data, accessId, message);
    return message;
  }

  async setLike(
    accessId: string,
    threadUuid: string,
    messageUuid: string,
    liked: boolean,
  ): Promise<{ likeCount: number; liked: boolean }> {
    const result = await this.userver.thread.setLike(threadUuid, messageUuid, accessId, liked);
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    return { likeCount: result.data.likeCount, liked: result.data.liked };
  }

  async upload(accessId: string, bytes: Buffer, mimeType: string, filename: string): Promise<GuestbookUpload> {
    const result = await this.userver.file.upload(bytes, {
      accessId,
      mimeType,
      originalFilename: filename,
    });
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    return { id: result.data.id, url: result.data.url };
  }

  async register(input: {
    username: string;
    password: string;
    nickname?: string;
    email?: string;
  }): Promise<LoginResult> {
    const username = input.username?.trim();
    if (!username) {
      throw new GuestbookError(400, "用户名不能为空");
    }
    const password = input.password;
    if (!password || password.length < 6) {
      throw new GuestbookError(400, "密码至少需要 6 位");
    }
    const result = await this.userver.user.createUser({
      username,
      password,
      nickname: input.nickname?.trim() || null,
      email: input.email?.trim() || null,
    });
    if (result.isf || !result.data) {
      throw new GuestbookError(400, result.msg);
    }
    return toLogin(result.data);
  }

  async login(account: string, password: string): Promise<LoginResult> {
    const value = account?.trim();
    if (!value || !password) {
      throw new GuestbookError(400, "账号和密码不能为空");
    }
    const result = await this.userver.user.loginByPassword(value, password);
    if (result.isf || !result.data) {
      throw new GuestbookError(401, result.msg);
    }
    return toLogin(result.data);
  }

  async userInfo(accessId: string): Promise<GuestbookUser> {
    const result = await this.userver.user.getUserInfo(accessId);
    if (result.isf || !result.data) {
      throw upstream(result);
    }
    return toUser(result.data);
  }

  private async resolveSection(): Promise<string> {
    const sections = await this.userver.thread.listSections({ page: 0, size: 100 });
    if (sections.isf || !sections.data) {
      throw upstream(sections);
    }
    const existing = sections.data.sectionList.find(
      (section: UThreadSectionData) => section.name.trim() === this.sectionName,
    );
    if (existing) {
      this.sectionUuid = existing.uuid;
      return existing.uuid;
    }
    const created = await this.userver.thread.createSection({
      name: this.sectionName,
      accessMode: UThreadSectionAccessMode.PUBLIC,
    });
    if (created.isf || !created.data) {
      throw upstream(created);
    }
    this.sectionUuid = created.data.uuid;
    return created.data.uuid;
  }

  private async notifyByMail(thread: GuestbookThread): Promise<void> {
    if (!this.notifyEmail) {
      return;
    }
    const result = await this.userver.mail.send({
      to: [this.notifyEmail],
      subject: "留言板新留言：" + thread.title,
      content: (thread.authorName ?? "匿名用户") + " 留言：\n\n" + thread.content + "\n\n留言地址：/threads/" + thread.uuid,
    });
    if (result.isf) {
      console.warn("[guestbook] 邮件提醒失败", result.code, result.msg);
    }
  }

  private async notifyAuthor(thread: UThreadData, accessId: string, message: GuestbookMessage): Promise<void> {
    if (!thread.authorAccessId || thread.authorAccessId === accessId) {
      return;
    }
    const result = await this.userver.notification.send({
      channel: "frontend",
      accessId: thread.authorAccessId,
      eventId: "guestbook-reply",
      title: "有人回复了你的留言",
      body: message.content.slice(0, 120),
      path: "/threads/" + thread.uuid,
    });
    if (result.isf) {
      console.warn("[guestbook] 回复通知失败", result.code, result.msg);
    }
  }
}

function toLogin(data: UserverLoginData): LoginResult {
  return { user: toUser(data.user), token: data.token };
}

function toUser(user: UserverUserInfo): GuestbookUser {
  return {
    accessId: user.accessId,
    username: user.username,
    nickname: user.nickname,
    avatar: user.avatar,
  };
}

function toThread(thread: UThreadData): GuestbookThread {
  return {
    uuid: thread.uuid,
    title: thread.title,
    content: thread.content,
    authorName: thread.authorName,
    authorAccessId: thread.authorAccessId,
    createdTime: thread.createdTime,
    lastMessageTime: thread.lastMessageTime,
    messageCount: thread.messageCount ?? 0,
  };
}

function toMessage(message: UThreadMessageData): GuestbookMessage {
  return {
    uuid: message.uuid,
    content: message.content,
    authorName: message.authorName,
    authorAccessId: message.authorAccessId,
    createdTime: message.createdTime,
    likeCount: message.likeCount,
    likedByViewer: message.likedByViewer,
    images: (message.images ?? []).map((image) => ({
      url: image.url,
      name: image.originalFilename ?? image.filename,
    })),
  };
}

function requireContent(content: string | undefined): string {
  const value = typeof content === "string" ? content.trim() : "";
  if (!value) {
    throw new GuestbookError(400, "内容不能为空");
  }
  if (value.length > 5000) {
    throw new GuestbookError(400, "内容不能超过 5000 字");
  }
  return value;
}

function normalizeTitle(title: string | undefined): string | null {
  const value = typeof title === "string" ? title.trim() : "";
  if (!value) {
    return null;
  }
  if (value.length > 256) {
    throw new GuestbookError(400, "标题不能超过 256 字");
  }
  return value;
}

function upstream(result: { code: string; msg: string; isf: boolean }): GuestbookError {
  return new GuestbookError(502, result.msg);
}

function threadFailure(result: { code: string; msg: string; isf: boolean }): GuestbookError {
  if (result.code === "HTTP_ERROR" || result.code === "INVALID_RESPONSE") {
    return new GuestbookError(502, result.msg);
  }
  return new GuestbookError(404, result.msg);
}
