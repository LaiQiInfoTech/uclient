import type { HttpClient } from "../http.js";
import { requireData, toResult } from "../result.js";
import type { CreateApiKey, UserverApiKey } from "../types/key.js";

export class ApiKeyResource {
  constructor(private readonly http: HttpClient) {}

  list() {
    return this.http.apiw<UserverApiKey[]>("GET", "/apikey").then(response => requireData(response, "读取站点 API Key"));
  }

  create(input: CreateApiKey = {}) {
    return this.http.apiw<UserverApiKey>("POST", "/apikey", { body: input }).then(response => requireData(response, "创建站点 API Key"));
  }

  createUser(userId: number, input: CreateApiKey = {}) {
    return this.http.apiw<UserverApiKey>("POST", "/apikey/user/" + encodeURIComponent(userId), { body: input }).then(response => requireData(response, "创建用户 API Key"));
  }

  rotate(uuid: string) {
    return this.http.apiw<UserverApiKey>("POST", keyPath(uuid) + "/rotate").then(response => requireData(response, "轮换站点 API Key"));
  }

  revoke(uuid: string) {
    return this.http.apiw<void>("DELETE", keyPath(uuid)).then(response => toResult(response, "撤销站点 API Key"));
  }
}

function keyPath(uuid: string): string {
  if (typeof uuid !== "string" || !/^[A-Za-z0-9_-]{1,256}$/.test(uuid)) throw new TypeError("无效的 API Key 标识");
  return "/apikey/" + uuid;
}
