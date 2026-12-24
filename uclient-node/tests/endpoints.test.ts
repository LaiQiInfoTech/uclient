import { afterAll, beforeAll, beforeEach, describe, expect, it } from "vitest";

import { Userver } from "../src/index.js";
import { Role, Status, UThreadSectionAccessMode } from "../src/types/enums.js";
import { sendJson, startFakeUserver } from "./support/server.js";
import type { FakeUserver } from "./support/server.js";

interface EndpointCase {
  name: string;
  call(userver: Userver): Promise<unknown>;
  method: string;
  path: string;
  query?: Record<string, string>;
  body?: unknown;
  headers?: Record<string, string>;
  siteHeaders?: boolean;
}

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

let server: FakeUserver;
let userver: Userver;

beforeAll(async () => {
  server = await startFakeUserver();
  userver = new Userver({ baseUrl: server.origin, website });
});

beforeEach(() => {
  server.requests.length = 0;
});

afterAll(async () => {
  await server.close();
});

const cases: EndpointCase[] = [
  {
    name: "list site API keys",
    call: (u) => u.key.list(),
    method: "GET",
    path: "/apiw/w/7/apikey",
  },
  {
    name: "create site API key",
    call: (u) => u.key.create({ name: "integration", maxPoints: 25 }),
    method: "POST",
    path: "/apiw/w/7/apikey",
    body: { name: "integration", maxPoints: 25 },
  },
  {
    name: "create delegated user API key",
    call: (u) => u.key.createUser(42, { name: "delegated" }),
    method: "POST",
    path: "/apiw/w/7/apikey/user/42",
    body: { name: "delegated" },
  },
  {
    name: "rotate site API key",
    call: (u) => u.key.rotate("key-1"),
    method: "POST",
    path: "/apiw/w/7/apikey/key-1/rotate",
  },
  {
    name: "revoke site API key",
    call: (u) => u.key.revoke("key-1"),
    method: "DELETE",
    path: "/apiw/w/7/apikey/key-1",
  },
  {
    name: "get AI user policy with query",
    call: (u) => u.ai.getPolicy(42),
    method: "GET",
    path: "/apiw/w/7/ai/policy",
    query: { userId: "42" },
  },
  {
    name: "get default AI policy without query",
    call: (u) => u.ai.getPolicy(),
    method: "GET",
    path: "/apiw/w/7/ai/policy",
  },
  {
    name: "reverse AI transfer with encoded remark",
    call: (u) => u.ai.reverseTransfer("ledger 1", "refund & restore"),
    method: "POST",
    path: "/apiw/w/7/ai/credit/transfer/ledger%201/reverse",
    query: { remark: "refund & restore" },
  },
  {
    name: "reverse AI transfer without remark",
    call: (u) => u.ai.reverseTransfer("ledger-1"),
    method: "POST",
    path: "/apiw/w/7/ai/credit/transfer/ledger-1/reverse",
  },
  {
    name: "get user info",
    call: (u) => u.user.getUserInfo("a b"),
    method: "GET",
    path: "/apiw/w/7/identity/user/a%20b/info",
  },
  {
    name: "list user info",
    call: (u) => u.user.listUserInfo(["a", "b"]),
    method: "POST",
    path: "/apiw/w/7/identity/user/info/list",
    body: ["a", "b"],
  },
  {
    name: "authorize user",
    call: (u) => u.user.authorize("alice"),
    method: "GET",
    path: "/apiw/w/7/identity/user/alice/login",
  },
  {
    name: "login",
    call: (u) => u.user.login({ account: "alice", password: "p", authType: "PASSWORD" }),
    method: "POST",
    path: "/apiw/w/7/identity/login",
    body: { account: "alice", password: "p", authType: "PASSWORD" },
  },
  {
    name: "create user",
    call: (u) => u.user.createUser({ username: "alice", password: "p", email: "a@b.c" }),
    method: "POST",
    path: "/apiw/w/7/identity/user",
    body: { username: "alice", password: "p", email: "a@b.c" },
  },
  {
    name: "get user by username",
    call: (u) => u.user.getUserByUsername("alice"),
    method: "GET",
    path: "/apiw/w/7/identity/user/username/alice",
  },
  {
    name: "update user roles",
    call: (u) => u.user.updateUserRoles("alice", [Role.USER]),
    method: "POST",
    path: "/apiw/w/7/identity/user/alice/role",
    body: { roles: ["USER"] },
  },
  {
    name: "generate file upload url",
    call: (u) => u.file.generateUploadUrl("alice", { mimeType: "image/png", originalFilename: "a.png", size: 3 }),
    method: "POST",
    path: "/apiw/w/7/file/upload-url",
    body: { accessId: "alice", mimeType: "image/png", originalFilename: "a.png", size: 3 },
  },
  {
    name: "generate website file upload url",
    call: (u) => u.file.generateWebsiteUploadUrl({ mimeType: "image/png" }),
    method: "POST",
    path: "/apiw/w/7/file/upload-url",
    body: { accessId: null, mimeType: "image/png", originalFilename: null, size: null },
  },
  {
    name: "resolve files",
    call: (u) => u.file.resolve("alice", [1, 2]),
    method: "POST",
    path: "/apiw/w/7/file/resolve",
    body: { accessId: "alice", fileIds: [1, 2] },
  },
  {
    name: "delete file",
    call: (u) => u.file.delete(5, "https://cdn/x"),
    method: "DELETE",
    path: "/apiw/w/7/file",
    body: { fileId: 5, downloadUrl: "https://cdn/x" },
  },
  {
    name: "send mail",
    call: (u) => u.mail.send({ to: ["a@b.c"], subject: "s", content: "c" }),
    method: "POST",
    path: "/apiw/w/7/mailbox/mail",
    body: { to: ["a@b.c"], subject: "s", content: "c" },
  },
  {
    name: "list mailboxes",
    call: (u) => u.mailbox.list(),
    method: "GET",
    path: "/apiw/w/7/mailbox",
  },
  {
    name: "save mailbox",
    call: (u) => u.mailbox.save({ name: "main", emailAddress: "a@b.c", providerPreset: "CUSTOM" }),
    method: "POST",
    path: "/apiw/w/7/mailbox",
    body: { name: "main", emailAddress: "a@b.c", providerPreset: "CUSTOM" },
  },
  {
    name: "delete mailbox",
    call: (u) => u.mailbox.delete(3),
    method: "DELETE",
    path: "/apiw/w/7/mailbox/3",
  },
  {
    name: "sync mailbox",
    call: (u) => u.mailbox.sync(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/sync",
  },
  {
    name: "test mailbox smtp",
    call: (u) => u.mailbox.testSmtp(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/test-smtp",
  },
  {
    name: "test mailbox imap",
    call: (u) => u.mailbox.testImap(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/test-imap",
  },
  {
    name: "list mailbox mail",
    call: (u) => u.mailbox.listMail(3),
    method: "GET",
    path: "/apiw/w/7/mailbox/3/mail",
    query: { limit: "50" },
  },
  {
    name: "get mailbox microsoft authorization",
    call: (u) => u.mailbox.getMicrosoftAuthorization(3),
    method: "GET",
    path: "/apiw/w/7/mailbox/3/oauth/outlook",
  },
  {
    name: "start mailbox microsoft authorization",
    call: (u) => u.mailbox.startMicrosoftAuthorization(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/oauth/outlook/start",
  },
  {
    name: "complete mailbox microsoft authorization",
    call: (u) => u.mailbox.completeMicrosoftAuthorization(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/oauth/outlook/complete",
  },
  {
    name: "clear mailbox microsoft authorization",
    call: (u) => u.mailbox.clearMicrosoftAuthorization(3),
    method: "POST",
    path: "/apiw/w/7/mailbox/3/oauth/outlook/clear",
  },
  {
    name: "send notification",
    call: (u) =>
      u.notification.send({
        channel: "frontend",
        accessId: "alice",
        eventId: "e1",
        title: "t",
        body: "b",
        url: "/m",
        thread: "thread-one",
      }),
    method: "POST",
    path: "/apiw/w/7/notification",
    body: { channel: "frontend", accessId: "alice", eventId: "e1", title: "t", body: "b", url: "/m", thread: "thread-one" },
  },
  {
    name: "bind notification device",
    call: (u) =>
      u.notification.bind("alice", {
        application: "android",
        installation: "i1",
        token: "t1",
        enabled: true,
        channels: ["frontend"],
      }),
    method: "PUT",
    path: "/apiw/w/7/notification/device",
    query: { accessId: "alice" },
    body: { application: "android", installation: "i1", token: "t1", enabled: true, channels: ["frontend"] },
  },
  {
    name: "disable notification device",
    call: (u) => u.notification.disable("alice", "android", "i1"),
    method: "DELETE",
    path: "/apiw/w/7/notification/device",
    query: { accessId: "alice", application: "android", installation: "i1" },
  },
  {
    name: "notification inbox",
    call: (u) => u.notification.inbox("alice", "frontend", 0, 20),
    method: "GET",
    path: "/apiw/w/7/notification",
    query: { accessId: "alice", channel: "frontend", offset: "0", limit: "20" },
  },
  {
    name: "unread notifications",
    call: (u) => u.notification.unread("alice", "frontend"),
    method: "GET",
    path: "/apiw/w/7/notification/unread",
    query: { accessId: "alice", channel: "frontend" },
  },
  {
    name: "read all notifications",
    call: (u) => u.notification.readAll("alice", "frontend"),
    method: "PUT",
    path: "/apiw/w/7/notification/read",
    query: { accessId: "alice", channel: "frontend" },
  },
  {
    name: "read notification",
    call: (u) => u.notification.read("alice", "frontend", "n-1"),
    method: "PUT",
    path: "/apiw/w/7/notification/n-1/read",
    query: { accessId: "alice", channel: "frontend" },
  },
  {
    name: "thread subscription",
    call: (u) => u.thread.getSubscription("t 1", "alice", "agent-1"),
    method: "GET",
    path: "/apiw/w/7/thread/t%201/subscription",
    query: { userAccessId: "alice", agentUuid: "agent-1" },
  },
  {
    name: "thread subscription for site",
    call: (u) => u.thread.getSubscription(null, "alice"),
    method: "GET",
    path: "/apiw/w/7/thread/subscription",
    query: { userAccessId: "alice" },
  },
  {
    name: "list threads",
    call: (u) => u.thread.list(),
    method: "GET",
    path: "/apiw/w/7/thread",
    query: { page: "0", size: "20" },
  },
  {
    name: "list threads by section",
    call: (u) => u.thread.list({ sectionUuid: "s-1", page: 1, size: 5 }),
    method: "GET",
    path: "/apiw/w/7/thread",
    query: { sectionUuid: "s-1", page: "1", size: "5" },
  },
  {
    name: "list threads by status",
    call: (u) => u.thread.listByStatus(Status.HIDDEN),
    method: "GET",
    path: "/apiw/w/7/thread/review",
    query: { status: "HIDDEN", page: "0", size: "20" },
  },
  {
    name: "list messages by status",
    call: (u) => u.thread.listMessagesByStatus(Status.NORMAL),
    method: "GET",
    path: "/apiw/w/7/thread/message/review",
    query: { status: "NORMAL", page: "0", size: "20" },
  },
  {
    name: "list thread sections",
    call: (u) => u.thread.listSections(),
    method: "GET",
    path: "/apiw/w/7/thread/section",
    query: { page: "0", size: "100" },
  },
  {
    name: "create thread section",
    call: (u) => u.thread.createSection({ name: "留言板", accessMode: UThreadSectionAccessMode.PUBLIC }),
    method: "POST",
    path: "/apiw/w/7/thread/section",
    body: { name: "留言板", accessMode: "PUBLIC" },
  },
  {
    name: "update thread section",
    call: (u) => u.thread.updateSection("s-1", { name: "新的" }),
    method: "PATCH",
    path: "/apiw/w/7/thread/section/s-1",
    body: { name: "新的" },
  },
  {
    name: "create thread",
    call: (u) => u.thread.create({ title: "标题", content: "内容", accessId: "alice", sectionUuid: "s-1" }),
    method: "POST",
    path: "/apiw/w/7/thread",
    body: { title: "标题", content: "内容", accessId: "alice", sectionUuid: "s-1" },
  },
  {
    name: "create direct thread",
    call: (u) =>
      u.thread.createDirect({
        title: "私聊",
        content: "hi",
        creatorAccessId: "alice",
        memberAccessIds: ["alice", "bob"],
        idempotencyKey: "k1",
      }),
    method: "POST",
    path: "/apiw/w/7/thread/direct",
    body: { title: "私聊", content: "hi", creatorAccessId: "alice", memberAccessIds: ["alice", "bob"], idempotencyKey: "k1" },
  },
  {
    name: "list direct inbox",
    call: (u) => u.thread.listDirectInbox("alice"),
    method: "GET",
    path: "/apiw/w/7/thread/direct/inbox",
    query: { accessId: "alice" },
  },
  {
    name: "mark thread read",
    call: (u) => u.thread.markRead("t-1", "alice"),
    method: "PUT",
    path: "/apiw/w/7/thread/t-1/read",
    query: { accessId: "alice" },
  },
  {
    name: "close thread",
    call: (u) => u.thread.close("t-1"),
    method: "POST",
    path: "/apiw/w/7/thread/t-1/close",
  },
  {
    name: "get thread",
    call: (u) => u.thread.get("t-1"),
    method: "GET",
    path: "/apiw/w/7/thread/t-1",
  },
  {
    name: "update thread",
    call: (u) => u.thread.update("t-1", { pinned: true }),
    method: "PATCH",
    path: "/apiw/w/7/thread/t-1",
    body: { pinned: true },
  },
  {
    name: "list thread messages",
    call: (u) => u.thread.listMessages("t-1", { viewerAccessId: "alice" }),
    method: "GET",
    path: "/apiw/w/7/thread/t-1/message",
    query: { viewerAccessId: "alice", page: "0", size: "50" },
  },
  {
    name: "create thread message",
    call: (u) => u.thread.createMessage("t-1", { content: "hi", accessId: "alice", fileIds: [1] }),
    method: "POST",
    path: "/apiw/w/7/thread/t-1/message",
    body: { content: "hi", accessId: "alice", fileIds: [1] },
  },
  {
    name: "like thread message",
    call: (u) => u.thread.setLike("t-1", "m-1", "alice", true),
    method: "PUT",
    path: "/apiw/w/7/thread/t-1/message/m-1/like",
    query: { accessId: "alice" },
  },
  {
    name: "unlike thread message",
    call: (u) => u.thread.setLike("t-1", "m-1", "alice", false),
    method: "DELETE",
    path: "/apiw/w/7/thread/t-1/message/m-1/like",
    query: { accessId: "alice" },
  },
  {
    name: "update thread message status",
    call: (u) => u.thread.updateMessageStatus("m-1", Status.HIDDEN),
    method: "PATCH",
    path: "/apiw/w/7/thread/message/m-1/status",
    query: { status: "HIDDEN" },
  },
  {
    name: "list thread aite users",
    call: (u) => u.thread.listAiteUsers("t-1"),
    method: "GET",
    path: "/apiw/w/7/thread/t-1/aite-user",
  },
  {
    name: "list direct messages",
    call: (u) => u.thread.listDirectMessages("t-1", "alice", { before: "m-9", limit: 5 }),
    method: "GET",
    path: "/apiw/w/7/thread/t-1/history",
    query: { accessId: "alice", limit: "5", before: "m-9" },
  },
  {
    name: "mark direct read through",
    call: (u) => u.thread.markReadThrough("t-1", "alice", "m-1"),
    method: "PUT",
    path: "/apiw/w/7/thread/t-1/read-through",
    query: { accessId: "alice", messageUuid: "m-1" },
  },
  {
    name: "create payment",
    call: (u) =>
      u.payment.create({ orderId: "o1", goodsId: "g1", goodsName: "商品", amount: 9.9, returnUrl: "https://x" }),
    method: "POST",
    path: "/apiw/w/7/payment",
    body: { orderId: "o1", goodsId: "g1", goodsName: "商品", amount: 9.9, returnUrl: "https://x" },
  },
  {
    name: "cancel payment",
    call: (u) => u.payment.cancel("p-1"),
    method: "POST",
    path: "/apiw/w/7/payment/p-1/cancel",
  },
  {
    name: "get payment result",
    call: (u) => u.payment.getResult("p-1"),
    method: "GET",
    path: "/apiw/w/7/payment/p-1/verify",
  },
  {
    name: "refund payment",
    call: (u) => u.payment.refund({ requestId: "r1", paymentUuid: "p-1", refundAmount: 1.5 }),
    method: "POST",
    path: "/apiw/w/7/payment/p-1/refund",
    body: { requestId: "r1", paymentUuid: "p-1", refundAmount: 1.5 },
  },
  {
    name: "get refund",
    call: (u) => u.payment.getRefund("r1"),
    method: "GET",
    path: "/apiw/w/7/payment/refund/r1",
  },
  {
    name: "manual refund",
    call: (u) =>
      u.payment.manualRefund("r1", {
        channel: "ALIPAY",
        transactionId: "tx",
        recipient: "a@b.c",
        fundingAccount: "acct",
        evidence: "shot",
        paidAt: "2026-01-01T00:00:00Z",
        operator: "admin",
      }),
    method: "POST",
    path: "/apiw/w/7/payment/refund/r1/manual",
    body: {
      channel: "ALIPAY",
      transactionId: "tx",
      recipient: "a@b.c",
      fundingAccount: "acct",
      evidence: "shot",
      paidAt: "2026-01-01T00:00:00Z",
      operator: "admin",
    },
  },
  {
    name: "create system payment clears user",
    call: (u) =>
      u.payment.createSystemPayment({ orderId: "o1", goodsId: "g1", goodsName: "g", amount: 1, userAccessId: "alice" }),
    method: "POST",
    path: "/apiw/w/7/payment",
    body: { orderId: "o1", goodsId: "g1", goodsName: "g", amount: 1, userAccessId: null },
  },
  {
    name: "get wallet",
    call: (u) => u.wallet.get(),
    method: "GET",
    path: "/apiw/w/7/payment/wallet",
  },
  {
    name: "list wallet transactions",
    call: (u) => u.wallet.listTransactions(10, 5),
    method: "GET",
    path: "/apiw/w/7/payment/wallet/transaction",
    query: { offset: "10", size: "5" },
  },
  {
    name: "create user transfer request",
    call: (u) =>
      u.wallet.createUserTransferRequest({ userAccessId: "alice", amount: 1, requestId: "r1", title: "t" }),
    method: "POST",
    path: "/apiw/w/7/payment/wallet/transfer-request/user",
    body: { userAccessId: "alice", amount: 1, requestId: "r1", title: "t" },
  },
  {
    name: "transfer user request if sufficient",
    call: (u) => u.wallet.transferUserRequestIfSufficient("r-1"),
    method: "POST",
    path: "/apiw/w/7/payment/wallet/transfer-request/user/r-1/transfer-if-sufficient",
  },
  {
    name: "create cashout",
    call: (u) => u.wallet.createCashout({ amount: 10, receiveType: "ALIPAY" }),
    method: "POST",
    path: "/apiw/w/7/payment/wallet/cashout",
    body: { amount: 10, receiveType: "ALIPAY" },
  },
  {
    name: "list cashouts",
    call: (u) => u.wallet.listCashouts(),
    method: "GET",
    path: "/apiw/w/7/payment/wallet/cashout",
    query: { offset: "0", size: "20" },
  },
  {
    name: "list rss sources",
    call: (u) => u.rss.listSources(5),
    method: "GET",
    path: "/apiw/w/7/rss/source",
    query: { limit: "5" },
  },
  {
    name: "list rss articles",
    call: (u) =>
      u.rss.listArticles({ sourceId: 2, keyword: "ai agent", since: "2026-01-01T00:00:00Z", limit: 10 }),
    method: "GET",
    path: "/apiw/w/7/rss/article",
    query: { sourceId: "2", keyword: "ai agent", since: "2026-01-01T00:00:00Z", limit: "10" },
  },
  {
    name: "get rss article",
    call: (u) => u.rss.getArticle({ articleUuid: "art-1", format: "text" }),
    method: "GET",
    path: "/apiw/w/7/rss/article/detail",
    query: { articleUuid: "art-1", format: "text" },
  },
  {
    name: "create agent",
    call: (u) => u.agent.create("alice", { name: "bot", permission: "READ_ONLY" }),
    method: "POST",
    path: "/apiw/w/7/identity/agent",
    body: { name: "bot", permission: "READ_ONLY" },
    headers: { "user-access-id": "alice" },
  },
  {
    name: "list agents",
    call: (u) => u.agent.list("alice"),
    method: "GET",
    path: "/apiw/w/7/identity/agent",
    headers: { "user-access-id": "alice" },
  },
  {
    name: "authorize agent",
    call: (u) => u.agent.authorize("alice", "agent-1", { permission: "READ_WRITE" }),
    method: "PUT",
    path: "/apiw/w/7/identity/agent/agent-1/authorization",
    body: { permission: "READ_WRITE" },
    headers: { "user-access-id": "alice" },
  },
  {
    name: "revoke agent",
    call: (u) => u.agent.revoke("alice", "agent-1"),
    method: "DELETE",
    path: "/apiw/w/7/identity/agent/agent-1",
    headers: { "user-access-id": "alice" },
  },
  {
    name: "authenticate agent",
    call: (u) => u.agent.authenticate("Bearer agent-secret"),
    method: "POST",
    path: "/apiw/w/7/identity/agent/authenticate",
    body: { token: "agent-secret" },
  },
  {
    name: "create event log",
    call: (u) => u.eventLog.create({ title: "t", logs: ["a"] }),
    method: "POST",
    path: "/apiw/w/7/event-log",
    body: { title: "t", logs: ["a"] },
  },
  {
    name: "create http content log",
    call: (u) => u.httpContentLog.create({ method: "GET", path: "/x" }),
    method: "POST",
    path: "/apiw/w/7/event-log/http-content-log",
    body: { method: "GET", path: "/x" },
  },
  {
    name: "track behavior",
    call: (u) => u.tracking.track("click"),
    method: "POST",
    path: "/apiw/w/7/counter/track",
    body: { key: "click" },
  },
  {
    name: "admin get stats",
    call: (u) => u.admin.getStats("Bearer admin"),
    method: "GET",
    path: "/apim/userver/statistic",
    headers: { authorization: "Bearer admin" },
    siteHeaders: false,
  },
  {
    name: "admin get website by id",
    call: (u) => u.admin.getWebsite("Bearer admin", 7),
    method: "GET",
    path: "/apim/userver/website/7",
    headers: { authorization: "Bearer admin" },
    siteHeaders: false,
  },
  {
    name: "admin create website with explicit owner",
    call: (u) => u.admin.saveWebsite("Bearer admin", { title: "Integration site" }, "creator-access-id"),
    method: "POST",
    path: "/apim/userver/website",
    query: { creatorAccessId: "creator-access-id" },
    body: { title: "Integration site" },
    headers: { authorization: "Bearer admin" },
    siteHeaders: false,
  },
];

describe("endpoint contracts", () => {
  it.each(cases)("$name", async (endpoint) => {
    await endpoint.call(userver);

    expect(server.requests).toHaveLength(1);
    const recorded = server.requests[0]!;
    expect(recorded.method).toBe(endpoint.method);
    expect(recorded.url.pathname).toBe(endpoint.path);
    expect(Object.fromEntries(recorded.url.searchParams)).toEqual(endpoint.query ?? {});
    if (endpoint.body !== undefined) {
      expect(JSON.parse(recorded.body)).toEqual(endpoint.body);
    } else {
      expect(recorded.body).toBe("");
    }
    for (const [name, value] of Object.entries(endpoint.headers ?? {})) {
      expect(recorded.headers[name]).toBe(value);
    }
    expect(recorded.headers["website-uuid"]).toBeUndefined();
    expect(recorded.headers["website-secret"]).toBeUndefined();
    if (endpoint.siteHeaders !== false) expect(recorded.headers.authorization).toBe("Bearer site-secret");
  });

  it("returns the notification url from the inbox", async () => {
    const inboxServer = await startFakeUserver((_request, response) => sendJson(response, {
      code: "1",
      msg: "no error",
      isf: false,
      data: [{
        id: "n-1", recipient: "alice", eventId: "event", title: "t", body: "b", url: "/m",
        createdTime: "2026-12-09T00:00:00Z", readTime: null, senderAccessId: null, channel: "frontend",
      }],
    }));
    try {
      const inbox = await new Userver({ baseUrl: inboxServer.origin, website }).notification.inbox("alice", "frontend", 0, 20);
      expect(inbox.isf).toBe(false);
      expect(inbox.data?.[0]?.url).toBe("/m");
    } finally {
      await inboxServer.close();
    }
  });
});
