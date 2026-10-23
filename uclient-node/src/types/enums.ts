export const AuthStatus = {
  NORMAL: "NORMAL",
  BANNED: "BANNED",
  EXPIRED: "EXPIRED",
  INVALID: "INVALID",
} as const;

export type AuthStatus = (typeof AuthStatus)[keyof typeof AuthStatus];

export const AuthType = {
  ID: "ID",
  PASSWORD: "PASSWORD",
  TOKEN: "TOKEN",
  CODE: "CODE",
  WECHAT: "WECHAT",
  WECHAT_MINIAPP: "WECHAT_MINIAPP",
  WECHAT_OPEN_ID: "WECHAT_OPEN_ID",
  QQ: "QQ",
  QQ_ANDROID: "QQ_ANDROID",
  WEBSITE_ACCESS_TOKEN: "WEBSITE_ACCESS_TOKEN",
} as const;

export type AuthType = (typeof AuthType)[keyof typeof AuthType];

export const Role = {
  ANONYMOUS: "ANONYMOUS",
  USER: "USER",
  ADMIN: "ADMIN",
  SYSTEM: "SYSTEM",
} as const;

export type Role = (typeof Role)[keyof typeof Role];

export const Status = {
  PREVIEW: "PREVIEW",
  NORMAL: "NORMAL",
  HIDDEN: "HIDDEN",
  BANNED: "BANNED",
  DELETED: "DELETED",
} as const;

export type Status = (typeof Status)[keyof typeof Status];

export const Gender = {
  UNKNOWN: "UNKNOWN",
  MALE: "MALE",
  FEMALE: "FEMALE",
  NON_BINARY: "NON_BINARY",
  TRANSGENDER: "TRANSGENDER",
  AGENDER: "AGENDER",
  OTHER: "OTHER",
  PREFER_NOT_TO_SAY: "PREFER_NOT_TO_SAY",
} as const;

export type Gender = (typeof Gender)[keyof typeof Gender];

export const ContactType = {
  EMAIL: "EMAIL",
  PHONE: "PHONE",
  UNKNOWN: "UNKNOWN",
} as const;

export type ContactType = (typeof ContactType)[keyof typeof ContactType];

export const UserOauthProvider = {
  WECHAT: "WECHAT",
  QQ: "QQ",
} as const;

export type UserOauthProvider = (typeof UserOauthProvider)[keyof typeof UserOauthProvider];

export const UserReceiveType = {
  BANK_CARD: "BANK_CARD",
  ALIPAY: "ALIPAY",
  WECHAT: "WECHAT",
} as const;

export type UserReceiveType = (typeof UserReceiveType)[keyof typeof UserReceiveType];

export const VerificationCodeScene = {
  LOGIN: "LOGIN",
  LOGIN_REGISTER: "LOGIN_REGISTER",
  RESET_PASSWORD: "RESET_PASSWORD",
  UPDATE_CONTACT_OLD: "UPDATE_CONTACT_OLD",
  UPDATE_CONTACT_NEW: "UPDATE_CONTACT_NEW",
  UPDATE_RECEIVE: "UPDATE_RECEIVE",
  CASHOUT: "CASHOUT",
} as const;

export type VerificationCodeScene = (typeof VerificationCodeScene)[keyof typeof VerificationCodeScene];

export const PaymentStatus = {
  WAITING_PAYMENT: "WAITING_PAYMENT",
  PAYMENT_FAILED: "PAYMENT_FAILED",
  PAYMENT_SUCCESS: "PAYMENT_SUCCESS",
} as const;

export type PaymentStatus = (typeof PaymentStatus)[keyof typeof PaymentStatus];

export const PaymentType = {
  ALIPAY_PC_WEB_PAY: "ALIPAY_PC_WEB_PAY",
  ALIPAY_PHONE_WEB_PAY: "ALIPAY_PHONE_WEB_PAY",
  WECHAT_JSAPI_PAY: "WECHAT_JSAPI_PAY",
  WECHAT_NATIVE_PAY: "WECHAT_NATIVE_PAY",
  WECHAT_H5_PAY: "WECHAT_H5_PAY",
  WECHAT_MINIAPP_PAY: "WECHAT_MINIAPP_PAY",
  BANK: "BANK",
  CASH: "CASH",
  POINTS: "POINTS",
} as const;

export type PaymentType = (typeof PaymentType)[keyof typeof PaymentType];

export const PayType = PaymentType;
export type PayType = PaymentType;

export const PaymentTerm = {
  SHORT: "SHORT",
  LONG: "LONG",
} as const;

export type PaymentTerm = (typeof PaymentTerm)[keyof typeof PaymentTerm];

export const RefundStatus = {
  PROCESSING: "PROCESSING",
  MANUAL_REQUIRED: "MANUAL_REQUIRED",
  SUCCESS: "SUCCESS",
  FAILED: "FAILED",
} as const;

export type RefundStatus = (typeof RefundStatus)[keyof typeof RefundStatus];

export const CashoutStatus = {
  PENDING: "PENDING",
  PROCESSING: "PROCESSING",
  SUCCESS: "SUCCESS",
  REJECTED: "REJECTED",
} as const;

export type CashoutStatus = (typeof CashoutStatus)[keyof typeof CashoutStatus];

export const WalletTransactionType = {
  PAYMENT_COLLECTION: "PAYMENT_COLLECTION",
  WEBSITE_SETTLEMENT: "WEBSITE_SETTLEMENT",
  POINT_RECHARGE: "POINT_RECHARGE",
  PAYMENT_REFUND: "PAYMENT_REFUND",
  WEBSITE_REFUND: "WEBSITE_REFUND",
  WEBSITE_REBATE: "WEBSITE_REBATE",
  WEBSITE_TRANSFER: "WEBSITE_TRANSFER",
  CASHOUT: "CASHOUT",
  CASHOUT_REFUND: "CASHOUT_REFUND",
  MANUAL_ADJUSTMENT: "MANUAL_ADJUSTMENT",
  OPENING_BALANCE: "OPENING_BALANCE",
} as const;

export type WalletTransactionType = (typeof WalletTransactionType)[keyof typeof WalletTransactionType];

export const WalletTransferRequestStatus = {
  PENDING_APPROVAL: "PENDING_APPROVAL",
  WAITING_FUNDS: "WAITING_FUNDS",
  COMPLETED: "COMPLETED",
  REJECTED: "REJECTED",
  CANCELLED: "CANCELLED",
} as const;

export type WalletTransferRequestStatus =
  (typeof WalletTransferRequestStatus)[keyof typeof WalletTransferRequestStatus];

export const WalletTransferTargetType = {
  USER: "USER",
  WEBSITE: "WEBSITE",
} as const;

export type WalletTransferTargetType = (typeof WalletTransferTargetType)[keyof typeof WalletTransferTargetType];

export const UThreadKind = {
  TOPIC: "TOPIC",
  DIRECT: "DIRECT",
} as const;

export type UThreadKind = (typeof UThreadKind)[keyof typeof UThreadKind];

export const UThreadAccessMode = {
  PUBLIC: "PUBLIC",
  ALLOW_LIST: "ALLOW_LIST",
} as const;

export type UThreadAccessMode = (typeof UThreadAccessMode)[keyof typeof UThreadAccessMode];

export const UThreadAttachmentAccess = {
  THREAD: "THREAD",
  SITE: "SITE",
} as const;

export type UThreadAttachmentAccess = (typeof UThreadAttachmentAccess)[keyof typeof UThreadAttachmentAccess];

export const UThreadSectionAccessMode = {
  PUBLIC: "PUBLIC",
  PROTECTED: "PROTECTED",
  PRIVATE: "PRIVATE",
} as const;

export type UThreadSectionAccessMode =
  (typeof UThreadSectionAccessMode)[keyof typeof UThreadSectionAccessMode];

export const AgentPermission = {
  READ_ONLY: "READ_ONLY",
  READ_WRITE: "READ_WRITE",
} as const;

export type AgentPermission = (typeof AgentPermission)[keyof typeof AgentPermission];

export const MailboxAuthType = {
  PASSWORD: "PASSWORD",
  MICROSOFT_OAUTH: "MICROSOFT_OAUTH",
} as const;

export type MailboxAuthType = (typeof MailboxAuthType)[keyof typeof MailboxAuthType];

export const MailboxProviderPreset = {
  CUSTOM: "CUSTOM",
  QQ: "QQ",
  OUTLOOK: "OUTLOOK",
  GMAIL: "GMAIL",
  NETEASE_163: "NETEASE_163",
  NETEASE_126: "NETEASE_126",
  YAHOO: "YAHOO",
  ICLOUD: "ICLOUD",
} as const;

export type MailboxProviderPreset =
  (typeof MailboxProviderPreset)[keyof typeof MailboxProviderPreset];
