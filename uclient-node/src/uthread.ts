import type { Status } from "./types/enums.js";
import type { CreateUThreadMessage } from "./types/thread.js";
import type { ThreadResource, MessageListOptions } from "./resources/thread.js";
import { unwrap } from "./result.js";

export class Uthread {
  constructor(private readonly threads: ThreadResource, readonly uuid: string) {
    if (!uuid?.trim()) throw new TypeError("thread uuid is required");
  }

  async details() {
    return unwrap(await this.threads.get(this.uuid));
  }

  async updateTitle(title: string) {
    return unwrap(await this.threads.update(this.uuid, { title }));
  }

  async reply(input: CreateUThreadMessage) {
    const message = unwrap(await this.threads.createMessage(this.uuid, input));
    return new UthreadMessage(this.threads, this.uuid, message.uuid);
  }

  async messages(options: MessageListOptions = {}) {
    return unwrap(await this.threads.listMessages(this.uuid, options));
  }

  async close() {
    return unwrap(await this.threads.close(this.uuid));
  }
}

export class UthreadMessage {
  constructor(private readonly threads: ThreadResource, private readonly threadUuid: string, readonly uuid: string) {
    if (!uuid?.trim()) throw new TypeError("message uuid is required");
  }

  async setLiked(accessId: string, liked: boolean) {
    return unwrap(await this.threads.setLike(this.threadUuid, this.uuid, accessId, liked));
  }

  async updateStatus(status: Status) {
    return unwrap(await this.threads.updateMessageStatus(this.uuid, status));
  }
}
