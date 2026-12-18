import type { OffsetDateTime } from "../result.js";

export interface ShortLinkView {
  code: string;
  shortUrl: string;
  targetUrl: string;
  createdTime: OffsetDateTime;
}
