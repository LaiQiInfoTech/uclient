import type {
  CashoutStatus,
  UserReceiveType,
  WalletTransactionType,
  WalletTransferRequestStatus,
  WalletTransferTargetType,
} from "./enums.js";

export interface UserverWallet {
  walletUuid: string;
  balance: number;
}

export interface UserverWalletTransaction {
  uuid: string;
  counterpartyWalletUuid: string | null;
  amount: number;
  balanceAfter: number;
  type: WalletTransactionType;
  businessUuid: string | null;
  leg: string | null;
  title: string | null;
  description: string | null;
  createdTime: string;
}

export interface UserverWalletTransactionPage {
  items: UserverWalletTransaction[];
  offset: number;
  size: number;
  total: number;
}

export interface UserverWalletTransferRequest {
  uuid: string;
  requestId: string;
  sourceWebsiteUuid: string | null;
  requesterWebsiteUuid: string | null;
  targetType: WalletTransferTargetType;
  targetWebsiteUuid: string | null;
  targetUserAccessId: string | null;
  amount: number;
  status: WalletTransferRequestStatus;
  title: string | null;
  description: string | null;
  createdTime: string;
  completedTime: string | null;
}

export interface CreateWebsiteUserTransferRequest {
  userAccessId: string;
  amount: number;
  requestId: string;
  title: string;
  description?: string | null;
}

export interface UserverCashout {
  uuid: string;
  amount: number;
  receiveType: UserReceiveType;
  status: CashoutStatus;
  remark: string | null;
  handlingRemark: string | null;
  createdTime: string;
  processingTime: string | null;
  completedTime: string | null;
}

export interface UserverCashoutPage {
  items: UserverCashout[];
  offset: number;
  size: number;
  total: number;
}

export interface CreateWebsiteCashout {
  amount: number;
  receiveType: UserReceiveType;
  remark?: string | null;
}
