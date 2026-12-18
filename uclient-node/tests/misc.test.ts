import { afterEach, beforeEach, describe, expect, it } from "vitest";

import { parseBasicAuthorization, Userver } from "../src/index.js";
import { startFakeUserver } from "./support/server.js";
import type { FakeUserver } from "./support/server.js";

const website = { id: 7, uuid: "site-uuid", secret: "site-secret" };

let server: FakeUserver;
let userver: Userver;

beforeEach(async () => {
  server = await startFakeUserver();
  userver = new Userver({ baseUrl: server.origin, website });
});

afterEach(async () => {
  await server.close();
});

describe("basic authorization", () => {
  it("parses account and password", () => {
    const result = parseBasicAuthorization("Basic " + Buffer.from("alice:p@ss").toString("base64"));

    expect(result.data).toEqual({ account: "alice", password: "p@ss", authType: "PASSWORD" });
    expect(result.isf).toBe(false);
  });

  it("rejects malformed headers", () => {
    expect(parseBasicAuthorization("").msg).toBe("认证信息不能为空");
    expect(parseBasicAuthorization("Bearer abc").msg).toBe("认证信息格式错误");
    expect(parseBasicAuthorization("Basic " + Buffer.from("nocolon").toString("base64")).msg).toBe("认证信息格式错误");
    expect(parseBasicAuthorization("Basic " + Buffer.from(":pwd").toString("base64")).msg).toBe("账号不能为空");
    expect(parseBasicAuthorization("Basic " + Buffer.from("alice:").toString("base64")).msg).toBe("密码不能为空");
  });

  it("logs in through the userver login endpoint", async () => {
    const result = await userver.user.loginByBasicAuthorization("Basic " + Buffer.from("alice:pwd").toString("base64"));

    expect(result.isf).toBe(true);
    expect(JSON.parse(server.requests[0]!.body)).toEqual({ account: "alice", password: "pwd", authType: "PASSWORD" });
  });

  it("does not call the server for malformed basic authorization", async () => {
    const result = await userver.user.loginByBasicAuthorization("Bearer abc");

    expect(result.isf).toBe(true);
    expect(server.requests).toHaveLength(0);
  });
});

describe("callback authentication", () => {
  it("accepts the configured website credentials", () => {
    expect(userver.callback.authenticate("site-uuid", "site-secret")).toEqual({
      code: "1",
      msg: "no error",
      data: null,
      isf: false,
    });
  });

  it("rejects missing or mismatched credentials", () => {
    expect(userver.callback.authenticate("", "site-secret").msg).toBe("missing header: Website-Uuid");
    expect(userver.callback.authenticate("site-uuid", "").msg).toBe("missing header: Website-Secret");
    expect(userver.callback.authenticate("other", "site-secret").msg).toBe("invalid Website-Uuid");
    expect(userver.callback.authenticate("site-uuid", "other").msg).toBe("invalid Website-Secret");
  });
});

describe("local guards", () => {
  it("refuses a refund without a payment uuid", async () => {
    const result = await userver.payment.refund({ requestId: "r1", refundAmount: 1 });

    expect(result).toEqual({ code: "-1", msg: "退款支付单不能为空", data: null, isf: true });
    expect(server.requests).toHaveLength(0);
  });

  it("refuses agent requests without a user access id", async () => {
    const result = await userver.agent.list(" ");

    expect(result.msg).toBe("认证凭据不能为空");
    expect(server.requests).toHaveLength(0);
  });

  it("builds a payment page url", () => {
    expect(userver.payment.buildPayUrl("p 1")).toBe(server.origin + "/payment/p%201");
  });

  it("exposes every resource", () => {
    expect(Object.keys(userver).sort()).toEqual(
      [
        "admin",
        "agent",
        "ai",
      "article",
        "callback",
        "config",
        "eventLog",
        "file",
        "httpContentLog",
        "key",
        "mail",
        "mailbox",
        "moderation",
        "notification",
        "payment",
        "question",
        "rss",
        "shortLink",
        "thread",
        "tracking",
        "user",
        "wallet",
      ].sort(),
    );
  });
});
