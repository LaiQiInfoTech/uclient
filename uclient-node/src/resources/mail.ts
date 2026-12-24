import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { toResult } from "../result.js";
import type { PostEmailData } from "../types/mail.js";

export class MailResource {
  constructor(private readonly http: HttpClient) {}

  send(email: PostEmailData): Promise<Result<null>> {
    return this.http.apiw<null>("POST", "/mailbox/mail", { body: email }).then((response) => toResult(response, "发送邮件"));
  }
}
