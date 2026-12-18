import type { HttpClient } from "../http.js";
import { requireData } from "../result.js";
import type { ShortLinkView } from "../types/short-link.js";

export class ShortLinkResource {
  constructor(private readonly http: HttpClient) {}

  create(targetUrl: string) {
    return this.http.api<ShortLinkView>("POST", "/short-link", { body: { targetUrl } })
      .then(response => requireData(response, "创建短链"));
  }
}
