import type {
  PaymentStatus,
  PaymentTerm,
  PaymentType,
  PayType,
  RefundStatus,
} from "./enums.js";

export interface CreatePayment {
  orderId: string;
  paymentTerm?: PaymentTerm;
  restartUrl?: string | null;
  userAccessId?: string | null;
  goodsId: string;
  goodsName: string;
  returnUrl?: string | null;
  amount: number;
  websiteShareRate?: number | null;
  wechatOpenId?: string | null;
  clientIp?: string | null;
  anonymous?: boolean | null;
  isOnline?: boolean | null;
}

export interface CreateRefund {
  requestId: string;
  manual?: boolean;
  paymentUuid?: string | null;
  refundAmount: number;
  refundReason?: string | null;
}

export interface ManualRefundEvidence {
  channel: "WECHAT" | "ALIPAY" | "BANK_TRANSFER" | "CASH" | "OTHER";
  transactionId: string;
  recipient: string;
  fundingAccount: string;
  evidence: string;
  paidAt: string;
  operator: string;
}

export interface UserverWebsitePayment {
  uuid: string;
  orderId: string;
  goodsId: string;
  userAccessId: string | null;
  websiteId: number;
  goodsName: string;
  orderAmount: number;
  receiptAmount: number;
  websiteShareRate: number | null;
  websiteAmount: number | null;
  refundAmount: number | null;
  reservedRefundAmount: number | null;
  payType: PayType;
  paymentStatus: PaymentStatus;
  createdTime: string;
  expiresAt: string | null;
  payableUntil: string | null;
  payable: boolean;
  returnUrl: string | null;
  online: boolean | null;
  paymentUrl: string | null;
  paymentType?: PaymentType;
}

export interface UserverRefund {
  uuid: string;
  paymentUuid: string;
  requestId: string;
  amount: number;
  status: RefundStatus;
  completedTime: string | null;
  failureCode: string | null;
  failureMessage: string | null;
  revision: number;
}
