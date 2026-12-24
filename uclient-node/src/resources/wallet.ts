import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { requireData } from "../result.js";
import type {
  CreateWebsiteCashout,
  CreateWebsiteUserTransferRequest,
  UserverCashout,
  UserverCashoutPage,
  UserverWallet,
  UserverWalletTransactionPage,
  UserverWalletTransferRequest,
} from "../types/wallet.js";

export class WalletResource {
  constructor(private readonly http: HttpClient) {}

  get(): Promise<Result<UserverWallet>> {
    return this.http
      .apiw<UserverWallet>("GET", "/payment/wallet")
      .then((response) => requireData(response, "查询站点钱包"));
  }

  listTransactions(offset = 0, size = 20): Promise<Result<UserverWalletTransactionPage>> {
    return this.http
      .apiw<UserverWalletTransactionPage>("GET", "/payment/wallet/transaction", { query: { offset, size } })
      .then((response) => requireData(response, "查询站点U点流水"));
  }

  createUserTransferRequest(request: CreateWebsiteUserTransferRequest): Promise<Result<UserverWalletTransferRequest>> {
    return this.http
      .apiw<UserverWalletTransferRequest>("POST", "/payment/wallet/transfer-request/user", { body: request })
      .then((response) => requireData(response, "创建用户转账请求"));
  }

  transferUserRequestIfSufficient(requestUuid: string): Promise<Result<UserverWalletTransferRequest>> {
    return this.http
      .apiw<UserverWalletTransferRequest>(
        "POST",
        "/payment/wallet/transfer-request/user/" + encodeURIComponent(requestUuid) + "/transfer-if-sufficient",
      )
      .then((response) => requireData(response, "执行用户转账请求"));
  }

  createCashout(request: CreateWebsiteCashout): Promise<Result<UserverCashout>> {
    return this.http
      .apiw<UserverCashout>("POST", "/payment/wallet/cashout", { body: request })
      .then((response) => requireData(response, "发起站点提现"));
  }

  listCashouts(offset = 0, size = 20): Promise<Result<UserverCashoutPage>> {
    return this.http
      .apiw<UserverCashoutPage>("GET", "/payment/wallet/cashout", { query: { offset, size } })
      .then((response) => requireData(response, "查询站点提现"));
  }
}
