import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { requireData } from "../result.js";
import type { SaveWebsiteDto, UserverStatsData, WebsiteData } from "../types/website.js";

export class AdminResource {
  constructor(private readonly http: HttpClient) {}

  saveWebsite(authorization: string, website: SaveWebsiteDto): Promise<Result<WebsiteData>> {
    return this.http
      .apim<WebsiteData>("POST", "/userver/website", { body: website, headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "保存站点"));
  }

  getWebsite(authorization: string, id: number): Promise<Result<WebsiteData>> {
    return this.http
      .apim<WebsiteData>("GET", "/userver/website/" + id, { headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "读取站点"));
  }

  getWebsiteBySecret(authorization: string, secret: string): Promise<Result<WebsiteData>> {
    return this.http
      .apim<WebsiteData>("GET", "/userver/website", {
        query: { secret },
        headers: authorizationHeaders(authorization),
      })
      .then((response) => requireData(response, "按密钥读取站点"));
  }

  getStats(authorization: string): Promise<Result<UserverStatsData>> {
    return this.http
      .apim<UserverStatsData>("GET", "/userver/stats", { headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "读取统计"));
  }
}

function authorizationHeaders(authorization: string): Record<string, string> {
  const value = authorization?.trim();
  return value ? { Authorization: value } : {};
}
