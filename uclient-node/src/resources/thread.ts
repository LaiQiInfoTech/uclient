import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { dataOrElse, requireData, toResult } from "../result.js";
import type { Status } from "../types/enums.js";
import type {
  CreateDirectUThread,
  CreateUThread,
  CreateUThreadMessage,
  CreateUThreadSection,
  UpdateUThread,
  UpdateUThreadSection,
  UThreadAiteUserData,
  UThreadData,
  UThreadInboxData,
  UThreadMessageData,
  UThreadMessageLikeState,
  UThreadMessagePage,
  UThreadMessageSlice,
  UThreadPage,
  UThreadSectionData,
  UThreadSectionPage,
  UThreadSubscription,
} from "../types/thread.js";

export interface PageOptions {
  page?: number;
  size?: number;
}

export interface ThreadListOptions extends PageOptions {
  sectionUuid?: string | null;
}

export interface MessageListOptions extends PageOptions {
  viewerAccessId?: string | null;
}

export interface DirectMessageOptions {
  before?: string | null;
  limit?: number;
}

export class ThreadResource {
  constructor(private readonly http: HttpClient) {}

  getSubscription(
    threadUuid: string | null,
    userAccessId: string,
    agentUuid?: string | null,
  ): Promise<Result<UThreadSubscription>> {
    const path = threadUuid === null ? "/thread/subscription" : "/thread/" + encodeURIComponent(threadUuid) + "/subscription";
    return this.http
      .apiw<UThreadSubscription>("GET", path, { query: { userAccessId, agentUuid } })
      .then((response) => requireData(response, "创建主题监听链接"));
  }

  list(options: ThreadListOptions = {}): Promise<Result<UThreadPage>> {
    return this.http
      .apiw<UThreadPage>("GET", "/thread", {
        query: { sectionUuid: options.sectionUuid, page: options.page ?? 0, size: options.size ?? 20 },
      })
      .then((response) => requireData(response, "查询主题"));
  }

  listByStatus(status: Status, options: PageOptions = {}): Promise<Result<UThreadPage>> {
    return this.http
      .apiw<UThreadPage>("GET", "/thread/review", { query: { status, page: options.page ?? 0, size: options.size ?? 20 } })
      .then((response) => requireData(response, "查询主题"));
  }

  listMessagesByStatus(status: Status, options: PageOptions = {}): Promise<Result<UThreadMessagePage>> {
    return this.http
      .apiw<UThreadMessagePage>("GET", "/thread/message/review", {
        query: { status, page: options.page ?? 0, size: options.size ?? 20 },
      })
      .then((response) => requireData(response, "查询回复"));
  }

  listSections(options: PageOptions = {}): Promise<Result<UThreadSectionPage>> {
    return this.http
      .apiw<UThreadSectionPage>("GET", "/thread/section", { query: { page: options.page ?? 0, size: options.size ?? 100 } })
      .then((response) => requireData(response, "查询主题分区"));
  }

  createSection(create: CreateUThreadSection): Promise<Result<UThreadSectionData>> {
    return this.http
      .apiw<UThreadSectionData>("POST", "/thread/section", { body: create })
      .then((response) => requireData(response, "创建主题分区"));
  }

  updateSection(uuid: string, update: UpdateUThreadSection): Promise<Result<UThreadSectionData>> {
    return this.http
      .apiw<UThreadSectionData>("PATCH", "/thread/section/" + encodeURIComponent(uuid), { body: update })
      .then((response) => requireData(response, "更新主题分区"));
  }

  create(create: CreateUThread): Promise<Result<UThreadData>> {
    return this.http
      .apiw<UThreadData>("POST", "/thread", { body: create })
      .then((response) => requireData(response, "创建主题"));
  }

  createDirect(create: CreateDirectUThread): Promise<Result<UThreadData>> {
    return this.http
      .apiw<UThreadData>("POST", "/thread/direct", { body: create })
      .then((response) => requireData(response, "创建私聊主题"));
  }

  listDirectInbox(accessId: string): Promise<Result<UThreadInboxData[]>> {
    return this.http
      .apiw<UThreadInboxData[]>("GET", "/thread/direct/inbox", { query: { accessId } })
      .then((response) => dataOrElse(response, "查询私聊", []));
  }

  markRead(threadUuid: string, accessId: string): Promise<Result<null>> {
    return this.http
      .apiw<null>("PUT", "/thread/" + encodeURIComponent(threadUuid) + "/read", { query: { accessId } })
      .then((response) => toResult(response, "标记主题已读"));
  }

  close(threadUuid: string): Promise<Result<UThreadData>> {
    return this.http
      .apiw<UThreadData>("POST", "/thread/" + encodeURIComponent(threadUuid) + "/close")
      .then((response) => requireData(response, "关闭主题"));
  }

  get(threadUuid: string): Promise<Result<UThreadData>> {
    return this.http
      .apiw<UThreadData>("GET", "/thread/" + encodeURIComponent(threadUuid))
      .then((response) => requireData(response, "读取主题"));
  }

  update(threadUuid: string, update: UpdateUThread): Promise<Result<UThreadData>> {
    return this.http
      .apiw<UThreadData>("PATCH", "/thread/" + encodeURIComponent(threadUuid), { body: update })
      .then((response) => requireData(response, "更新主题"));
  }

  listMessages(threadUuid: string, options: MessageListOptions = {}): Promise<Result<UThreadMessagePage>> {
    return this.http
      .apiw<UThreadMessagePage>("GET", "/thread/" + encodeURIComponent(threadUuid) + "/message", {
        query: {
          viewerAccessId: options.viewerAccessId,
          page: options.page ?? 0,
          size: options.size ?? 50,
        },
      })
      .then((response) => requireData(response, "查询回复"));
  }

  createMessage(threadUuid: string, create: CreateUThreadMessage): Promise<Result<UThreadMessageData>> {
    return this.http
      .apiw<UThreadMessageData>("POST", "/thread/" + encodeURIComponent(threadUuid) + "/message", { body: create })
      .then((response) => requireData(response, "创建回复"));
  }

  setLike(
    threadUuid: string,
    messageUuid: string,
    accessId: string,
    liked: boolean,
  ): Promise<Result<UThreadMessageLikeState>> {
    const path =
      "/thread/" +
      encodeURIComponent(threadUuid) +
      "/message/" +
      encodeURIComponent(messageUuid) +
      "/like";
    return this.http
      .apiw<UThreadMessageLikeState>(liked ? "PUT" : "DELETE", path, { query: { accessId } })
      .then((response) => requireData(response, liked ? "点赞回复" : "取消回复点赞"));
  }

  updateMessageStatus(messageUuid: string, status: Status): Promise<Result<UThreadMessageData>> {
    return this.http
      .apiw<UThreadMessageData>("PATCH", "/thread/message/" + encodeURIComponent(messageUuid) + "/status", {
        query: { status },
      })
      .then((response) => requireData(response, "更新回复"));
  }

  listAiteUsers(threadUuid: string): Promise<Result<UThreadAiteUserData[]>> {
    return this.http
      .apiw<UThreadAiteUserData[]>("GET", "/thread/" + encodeURIComponent(threadUuid) + "/aite-user")
      .then((response) => dataOrElse(response, "查询可艾特用户", []));
  }

  listDirectMessages(
    threadUuid: string,
    accessId: string,
    options: DirectMessageOptions = {},
  ): Promise<Result<UThreadMessageSlice>> {
    return this.http
      .apiw<UThreadMessageSlice>("GET", "/thread/" + encodeURIComponent(threadUuid) + "/history", {
        query: { accessId, limit: options.limit ?? 50, before: options.before },
      })
      .then((response) => requireData(response, "读取私聊历史"));
  }

  markReadThrough(threadUuid: string, accessId: string, messageUuid: string): Promise<Result<null>> {
    return this.http
      .apiw<null>("PUT", "/thread/" + encodeURIComponent(threadUuid) + "/read-through", {
        query: { accessId, messageUuid },
      })
      .then((response) => toResult(response, "确认会话已读位置"));
  }
}
