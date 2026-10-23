import type { MailboxAuthType, MailboxProviderPreset, Status } from "./enums.js";

export interface SaveMailbox {
  id?: number | null;
  key?: string | null;
  name?: string | null;
  emailAddress?: string | null;
  username?: string | null;
  password?: string | null;
  fromName?: string | null;
  smtpHost?: string | null;
  smtpPort?: number | null;
  smtpSsl?: boolean | null;
  imapHost?: string | null;
  imapPort?: number | null;
  imapSsl?: boolean | null;
  providerPreset?: MailboxProviderPreset | null;
  authType?: MailboxAuthType | null;
  capability?: string | null;
  listenerEnabled?: boolean | null;
  listenerFolder?: string | null;
  contentTemplate?: string | null;
  healthCheckExcluded?: boolean | null;
  status?: Status | null;
}

export interface UserverMailboxData {
  id: number;
  uuid: string;
  key: string;
  websiteId: number | null;
  name: string;
  emailAddress: string;
  username: string;
  fromName: string | null;
  smtpHost: string | null;
  smtpPort: number | null;
  smtpSsl: boolean | null;
  imapHost: string | null;
  imapPort: number | null;
  imapSsl: boolean | null;
  providerPreset: MailboxProviderPreset;
  authType: MailboxAuthType;
  capability: string | null;
  listenerEnabled: boolean | null;
  listenerFolder: string | null;
  contentTemplate: string | null;
  lastSendTime: string | null;
  lastReceiveTime: string | null;
  lastSyncTime: string | null;
  lastError: string | null;
  healthCheckExcluded: boolean | null;
  status: Status;
  createdTime: string;
  updatedTime: string;
}
