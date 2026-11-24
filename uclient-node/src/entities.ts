import type { NotificationResource } from "./resources/notification.js";
import type { FileResource } from "./resources/file.js";
import type { UserverFileData } from "./types/index.js";
import type { ArticleInput } from "./types/article.js";
import type { ArticleResource } from "./resources/article.js";
import type { MailboxResource } from "./resources/mailbox.js";
import type { ManualRefundEvidence } from "./types/payment.js";
import type { PaymentResource } from "./resources/payment.js";
import type { QuestionResource } from "./resources/question.js";
import { unwrap, ensureSuccess } from "./result.js";

export class Uquestion {
  constructor(private readonly operations: QuestionResource, readonly uuid: string) {
    if (!uuid?.trim()) throw new TypeError("Invalid uuid");
  }

  async details() {
    return unwrap(await this.operations.get(this.uuid));
  }

  async answer(answer: string) {
    return unwrap(await this.operations.answer(this.uuid, answer));
  }
}

export class Uarticle {
  constructor(private readonly operations: ArticleResource, readonly uuid: string) {
    if (!uuid?.trim()) throw new TypeError("Invalid uuid");
  }

  async update(input: ArticleInput) {
    return unwrap(await this.operations.save(this.uuid, input));
  }

  async delete() {
    ensureSuccess(await this.operations.delete(this.uuid));
  }
}

export class Upayment {
  constructor(private readonly operations: PaymentResource, readonly uuid: string) {
    if (!uuid?.trim()) throw new TypeError("Invalid uuid");
  }

  async details() {
    return unwrap(await this.operations.getResult(this.uuid));
  }

  async cancel() {
    return unwrap(await this.operations.cancel(this.uuid));
  }

  payUrl() {
    return this.operations.buildPayUrl(this.uuid);
  }
}

export class Urefund {
  constructor(private readonly operations: PaymentResource, readonly requestId: string) {
    if (!requestId?.trim()) throw new TypeError("Invalid requestId");
  }

  async details() {
    return unwrap(await this.operations.getRefund(this.requestId));
  }

  async completeManually(evidence: ManualRefundEvidence) {
    return unwrap(await this.operations.manualRefund(this.requestId, evidence));
  }
}

export class Umailbox {
  constructor(private readonly operations: MailboxResource, readonly id: number) {
    if (!Number.isSafeInteger(id) || id <= 0) throw new TypeError("Invalid id");
  }

  async sync() {
    return unwrap(await this.operations.sync(this.id));
  }

  async messages(limit: number) {
    return unwrap(await this.operations.listMail(this.id, limit));
  }

  async testSmtp() {
    ensureSuccess(await this.operations.testSmtp(this.id));
  }

  async testImap() {
    ensureSuccess(await this.operations.testImap(this.id));
  }

  async delete() {
    ensureSuccess(await this.operations.delete(this.id));
  }
}

export class Uinbox {
  constructor(private readonly notifications: NotificationResource, readonly accessId: string, readonly channel: string) {}

  async list(offset: number, limit: number) {
    return unwrap(await this.notifications.inbox(this.accessId, this.channel, offset, limit));
  }

  async unread() {
    return unwrap(await this.notifications.unread(this.accessId, this.channel));
  }

  async read(notificationId: string) {
    return unwrap(await this.notifications.read(this.accessId, this.channel, notificationId));
  }

  async readAll() {
    return unwrap(await this.notifications.readAll(this.accessId, this.channel));
  }
}

export class Ufile {
  constructor(private readonly files: FileResource, readonly data: UserverFileData) {}

  async delete() {
    ensureSuccess(await this.files.delete(this.data.id, this.data.url));
  }
}
