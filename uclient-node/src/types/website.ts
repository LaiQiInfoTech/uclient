import type { Status } from "./enums.js";

export interface WebsiteData {
  id: number;
  uuid: string;
  key: string;
  title: string;
  description: string | null;
  logoUrl: string | null;
  userTokenSecret: string | null;
  secret: string;
  domain: string | null;
  allowedRedirectOrigins: string[] | null;
  userAgreementUrl: string | null;
  userPrivacyPolicyUrl: string | null;
  callbackPathPrefix: string | null;
  status: Status;
  createdTime: string;
  updatedTime: string;
}

export interface SaveWebsiteDto {
  id?: number | null;
  key?: string | null;
  title?: string | null;
  description?: string | null;
  logoUrl?: string | null;
  accessTokenSecret?: string | null;
  secret?: string | null;
  domain?: string | null;
  allowedRedirectOrigins?: string[] | null;
  userAgreementUrl?: string | null;
  userPrivacyPolicyUrl?: string | null;
  callbackPathPrefix?: string | null;
  status?: Status | null;
}

export interface UserverStatsData {
  userCount: number;
  websiteCount: number;
  fileCount: number;
  paymentCount: number;
  mailCount: number;
  eventLogCount: number;
  codeCount: number;
  recentTenMailReceiveDelayMillis: number;
}
