import type { UserverConfig } from "../config.js";
import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { failure, requireData } from "../result.js";
import type {
  CreatePayment,
  CreateRefund,
  ManualRefundEvidence,
  UserverRefund,
  UserverWebsitePayment,
} from "../types/payment.js";

export class PaymentResource {
  constructor(
    private readonly http: HttpClient,
    private readonly config: UserverConfig,
  ) {}

  create(create: CreatePayment): Promise<Result<UserverWebsitePayment>> {
    return this.http
      .apiw<UserverWebsitePayment>("POST", "/payment", { body: create })
      .then((response) => requireData(response, "创建支付单"));
  }

  cancel(paymentUuid: string): Promise<Result<UserverWebsitePayment>> {
    return this.http
      .apiw<UserverWebsitePayment>("POST", "/payment/" + encodeURIComponent(paymentUuid) + "/cancel")
      .then((response) => requireData(response, "取消支付单"));
  }

  getResult(paymentUuid: string): Promise<Result<UserverWebsitePayment>> {
    return this.http
      .apiw<UserverWebsitePayment>("GET", "/payment/" + encodeURIComponent(paymentUuid) + "/verify")
      .then((response) => requireData(response, "查询支付单"));
  }

  refund(create: CreateRefund): Promise<Result<UserverRefund>> {
    const paymentUuid = create.paymentUuid?.trim();
    if (!paymentUuid) {
      return Promise.resolve(failure("-1", "退款支付单不能为空"));
    }
    return this.http
      .apiw<UserverRefund>("POST", "/payment/" + encodeURIComponent(paymentUuid) + "/refund", { body: create })
      .then((response) => requireData(response, "申请退款"));
  }

  getRefund(requestId: string): Promise<Result<UserverRefund>> {
    return this.http
      .apiw<UserverRefund>("GET", "/payment/refund/" + encodeURIComponent(requestId))
      .then((response) => requireData(response, "查询退款"));
  }

  manualRefund(requestId: string, evidence: ManualRefundEvidence): Promise<Result<UserverRefund>> {
    return this.http
      .apiw<UserverRefund>("POST", "/payment/refund/" + encodeURIComponent(requestId) + "/manual", { body: evidence })
      .then((response) => requireData(response, "登记人工退款"));
  }

  createSystemPayment(create: CreatePayment): Promise<Result<UserverWebsitePayment>> {
    return this.create({ ...create, userAccessId: null });
  }

  buildPayUrl(paymentUuid: string): string {
    return this.config.origin + "/payment/" + encodeURIComponent(paymentUuid);
  }
}
