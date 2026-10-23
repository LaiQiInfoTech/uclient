import type { MailboxAuthType } from "./enums.js";

export interface PostEmailData {
  to: string[];
  subject: string;
  content: string;
  htmlContent?: string | null;
}

export interface UserverMailData {
  id: number;
  messageId: string;
  messageNumber: number | null;
  subject: string;
  fromAddress: string;
  toAddresses: string[];
  preview: string;
  body: string;
  sentTime: string | null;
  receivedTime: string | null;
  seen: boolean | null;
}

export interface UserverMailMicrosoftAuthorizationData {
  authType: MailboxAuthType;
  authorized: boolean | null;
  accessTokenExpireTime: string | null;
}

export interface UserverMailMicrosoftAuthorizationStartData {
  authorizationUrl: string;
  expectedMailbox: string;
  message: string;
  expiresInSeconds: number | null;
}
