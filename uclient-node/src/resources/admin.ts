import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { requireData } from "../result.js";
import type { SaveWebsiteDto, UserverStatsData, WebsiteData } from "../types/website.js";

export class AdminResource {
  constructor(private readonly http: HttpClient) {}

  saveWebsite(authorization: string, website: SaveWebsiteDto, creatorAccessId?: string): Promise<Result<WebsiteData>> {
    return this.http
      .apim<WebsiteData>("POST", "/userver/website", { body: website, query: { creatorAccessId }, headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "保存站点"));
  }

  getWebsite(authorization: string, id: number): Promise<Result<WebsiteData>> {
    return this.http
      .apim<WebsiteData>("GET", "/userver/website/" + id, { headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "读取站点"));
  }

  getStats(authorization: string): Promise<Result<UserverStatsData>> {
    return this.http
      .apim<UserverStatsData>("GET", "/userver/statistic", { headers: authorizationHeaders(authorization) })
      .then((response) => requireData(response, "读取统计"));
  }
}

function authorizationHeaders(authorization: string): Record<string, string> {
  const value = authorization?.trim();
  return value ? { Authorization: value } : {};
}
