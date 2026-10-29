import type {HttpClient} from "../http.js";
import {requireData} from "../result.js";
import type {AiWebsitePolicy, BatchTransferAiCredit, CreateAiKey, TransferAiCredit, UserverAiCredit, UserverAiKey, UserverAiCreditPlan, UserverAiCreditOrder} from "../types/ai.js";

export class AiResource {
  constructor(private readonly http: HttpClient) {}
  getCredit(): Promise<import("../result.js").Result<UserverAiCredit>> { return this.http.apiw<UserverAiCredit>("GET", "/ai").then(r => requireData(r, "查询 AI 算力点")); }
  listKey(): Promise<import("../result.js").Result<UserverAiKey[]>> { return this.http.apiw<UserverAiKey[]>("GET", "/ai/key").then(r => requireData(r, "查询 AI API Key")); }
  createKey(request: CreateAiKey = {}): Promise<import("../result.js").Result<UserverAiKey>> { return this.http.apiw<UserverAiKey>("POST", "/ai/key", {body: request}).then(r => requireData(r, "创建 AI API Key")); }
  createUserKey(userId: number, request: CreateAiKey = {}): Promise<import("../result.js").Result<UserverAiKey>> { return this.http.apiw<UserverAiKey>("POST", "/ai/key/user/" + encodeURIComponent(userId), {body: request}).then(r => requireData(r, "为用户创建 AI API Key")); }
  transfer(request: TransferAiCredit): Promise<import("../result.js").Result<UserverAiCredit>> { return this.http.apiw<UserverAiCredit>("POST", "/ai/credit/transfer", {body: request}).then(r => requireData(r, "转移 AI 算力点")); }
  transferBatch(request: BatchTransferAiCredit): Promise<import("../result.js").Result<void>> { return this.http.apiw<void>("POST", "/ai/credit/transfer/batch", {body: request}).then(r => requireData(r, "批量转移 AI 算力点")); }
  reverseTransfer(ledgerUuid: string, remark?: string): Promise<import("../result.js").Result<void>> { return this.http.apiw<void>("POST", "/ai/credit/transfer/" + encodeURIComponent(ledgerUuid) + "/reverse", {searchParams: remark ? {remark} : undefined}).then(r => requireData(r, "撤回 AI 算力点转移")); }
  getPolicy(userId?: number): Promise<import("../result.js").Result<AiWebsitePolicy>> { return this.http.apiw<AiWebsitePolicy>("GET", "/ai/policy", {searchParams: userId === undefined ? undefined : {userId}}).then(r => requireData(r, "查询 AI 用户策略")); }
  updatePolicy(policy: AiWebsitePolicy): Promise<import("../result.js").Result<AiWebsitePolicy>> { return this.http.apiw<AiWebsitePolicy>("PUT", "/ai/policy", {body: policy}).then(r => requireData(r, "更新 AI 用户策略")); }
  listCreditPlans(): Promise<import("../result.js").Result<UserverAiCreditPlan[]>> { return this.http.apiw<UserverAiCreditPlan[]>("GET", "/ai/credit/plan").then(r => requireData(r, "查询 AI 算力方案")); }
  createCreditOrder(planUuid: string): Promise<import("../result.js").Result<UserverAiCreditOrder>> { return this.http.apiw<UserverAiCreditOrder>("POST", "/ai/credit/order", {body: {planUuid}}).then(r => requireData(r, "创建 AI 算力充值订单")); }
  payCreditOrder(orderUuid: string): Promise<import("../result.js").Result<void>> { return this.http.apiw<void>("POST", "/ai/credit/order/" + encodeURIComponent(orderUuid) + "/pay").then(r => requireData(r, "使用站点 U 点支付 AI 算力订单")); }
}
