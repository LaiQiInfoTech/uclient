import type {HttpClient} from "../http.js";
import {requireData} from "../result.js";
import type {CreateAiKey, TransferAiCredit, UserverAiCredit, UserverAiKey} from "../types/ai.js";

export class AiResource {
  constructor(private readonly http: HttpClient) {}
  getCredit(): Promise<import("../result.js").Result<UserverAiCredit>> { return this.http.apiw<UserverAiCredit>("GET", "/ai").then(r => requireData(r, "查询 AI 算力点")); }
  listKey(): Promise<import("../result.js").Result<UserverAiKey[]>> { return this.http.apiw<UserverAiKey[]>("GET", "/ai/key").then(r => requireData(r, "查询 AI API Key")); }
  createKey(request: CreateAiKey = {}): Promise<import("../result.js").Result<UserverAiKey>> { return this.http.apiw<UserverAiKey>("POST", "/ai/key", {body: request}).then(r => requireData(r, "创建 AI API Key")); }
  createUserKey(userId: number, request: CreateAiKey = {}): Promise<import("../result.js").Result<UserverAiKey>> { return this.http.apiw<UserverAiKey>("POST", "/ai/key/user/" + encodeURIComponent(userId), {body: request}).then(r => requireData(r, "为用户创建 AI API Key")); }
  transfer(request: TransferAiCredit): Promise<import("../result.js").Result<UserverAiCredit>> { return this.http.apiw<UserverAiCredit>("POST", "/ai/credit/transfer", {body: request}).then(r => requireData(r, "转移 AI 算力点")); }
}
