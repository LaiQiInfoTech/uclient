export interface SendNotification {
  channel: string;
  accessId: string;
  eventId: string;
  title: string;
  body: string;
  url?: string | null;
  coalescingKey?: string | null;
  senderAccessId?: string | null;
  thread?: string | null;
}

export interface RegisterNotificationDevice {
  application: string;
  installation: string;
  token: string;
  enabled: boolean;
  channels: string[];
}

export interface UserverNotification {
  id: string;
  recipient: string;
  eventId: string;
  title: string;
  body: string;
  url: string | null;
  createdTime: string;
  readTime: string | null;
  senderAccessId: string | null;
  channel: string;
}
