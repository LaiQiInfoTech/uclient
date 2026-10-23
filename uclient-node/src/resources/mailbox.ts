import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { dataOrElse, requireData, toResult } from "../result.js";
import type {
  UserverMailData,
  UserverMailMicrosoftAuthorizationData,
  UserverMailMicrosoftAuthorizationStartData,
} from "../types/mail.js";
import type { UserverMailboxData, SaveMailbox } from "../types/mailbox.js";

export class MailboxResource {
  constructor(private readonly http: HttpClient) {}

  list(): Promise<Result<UserverMailboxData[]>> {
    return this.http
      .apiw<UserverMailboxData[]>("GET", "/mailbox")
      .then((response) => dataOrElse(response, "获取邮箱列表", []));
  }

  save(mailbox: SaveMailbox): Promise<Result<UserverMailboxData>> {
    return this.http
      .apiw<UserverMailboxData>("POST", "/mailbox", { body: mailbox })
      .then((response) => requireData(response, "保存邮箱"));
  }

  delete(mailboxId: number): Promise<Result<null>> {
    return this.http
      .apiw<null>("DELETE", "/mailbox/" + mailboxId)
      .then((response) => toResult(response, "删除邮箱"));
  }

  sync(mailboxId: number): Promise<Result<number>> {
    return this.http
      .apiw<number>("POST", "/mailbox/" + mailboxId + "/sync")
      .then((response) => requireData(response, "同步邮箱"));
  }

  testSmtp(mailboxId: number): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/mailbox/" + mailboxId + "/test-smtp")
      .then((response) => toResult(response, "测试SMTP"));
  }

  testImap(mailboxId: number): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/mailbox/" + mailboxId + "/test-imap")
      .then((response) => toResult(response, "测试IMAP"));
  }

  listMail(mailboxId: number, limit = 50): Promise<Result<UserverMailData[]>> {
    return this.http
      .apiw<UserverMailData[]>("GET", "/mailbox/" + mailboxId + "/mail", { query: { limit } })
      .then((response) => dataOrElse(response, "获取收件列表", []));
  }

  getMicrosoftAuthorization(mailboxId: number): Promise<Result<UserverMailMicrosoftAuthorizationData>> {
    return this.http
      .apiw<UserverMailMicrosoftAuthorizationData>("GET", "/mailbox/" + mailboxId + "/oauth/outlook")
      .then((response) => requireData(response, "读取Microsoft授权"));
  }

  startMicrosoftAuthorization(mailboxId: number): Promise<Result<UserverMailMicrosoftAuthorizationStartData>> {
    return this.http
      .apiw<UserverMailMicrosoftAuthorizationStartData>("POST", "/mailbox/" + mailboxId + "/oauth/outlook/start")
      .then((response) => requireData(response, "开始Microsoft授权"));
  }

  completeMicrosoftAuthorization(mailboxId: number): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/mailbox/" + mailboxId + "/oauth/outlook/complete")
      .then((response) => toResult(response, "完成Microsoft授权"));
  }

  clearMicrosoftAuthorization(mailboxId: number): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/mailbox/" + mailboxId + "/oauth/outlook/clear")
      .then((response) => toResult(response, "清除Microsoft授权"));
  }
}
