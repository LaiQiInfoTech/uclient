import type { UserverConfig } from "../config.js";
import type { Result } from "../result.js";
import { failure, success } from "../result.js";

export class CallbackResource {
  constructor(private readonly config: UserverConfig) {}

  authenticate(uuid: string | null | undefined, secret: string | null | undefined): Result<null> {
    if (!uuid || !uuid.trim()) {
      return failure("-1", "missing header: Website-Uuid");
    }
    if (!secret || !secret.trim()) {
      return failure("-1", "missing header: Website-Secret");
    }
    if (uuid !== this.config.website.uuid) {
      return failure("-1", "invalid Website-Uuid");
    }
    if (secret !== this.config.website.secret) {
      return failure("-1", "invalid Website-Secret");
    }
    return success(null);
  }
}
