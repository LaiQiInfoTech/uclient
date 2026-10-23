import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { requireData, toResult } from "../result.js";
import type {
  RegisterNotificationDevice,
  SendNotification,
  UserverNotification,
} from "../types/notification.js";

export class NotificationResource {
  constructor(private readonly http: HttpClient) {}

  send(notification: SendNotification): Promise<Result<string>> {
    return this.http
      .apiw<string>("POST", "/notification", { body: notification })
      .then((response) => toResult(response, "发送通知"));
  }

  bind(accessId: string, device: RegisterNotificationDevice): Promise<Result<null>> {
    return this.http
      .apiw<null>("PUT", "/notification/device", { query: { accessId }, body: device })
      .then((response) => toResult(response, "绑定通知设备"));
  }

  disable(accessId: string, application: string, installation: string): Promise<Result<boolean>> {
    return this.http
      .apiw<boolean>("DELETE", "/notification/device", { query: { accessId, application, installation } })
      .then((response) => toResult(response, "停用通知设备"));
  }

  inbox(accessId: string, channel: string, offset: number, limit: number): Promise<Result<UserverNotification[]>> {
    return this.http
      .apiw<UserverNotification[]>("GET", "/notification", { query: { accessId, channel, offset, limit } })
      .then((response) => toResult(response, "读取通知"));
  }

  unread(accessId: string, channel: string): Promise<Result<number>> {
    return this.http
      .apiw<number>("GET", "/notification/unread", { query: { accessId, channel } })
      .then((response) => toResult(response, "读取未读数量"));
  }

  readAll(accessId: string, channel: string): Promise<Result<number>> {
    return this.http
      .apiw<number>("PUT", "/notification/read", { query: { accessId, channel } })
      .then((response) => toResult(response, "全部通知标为已读"));
  }

  read(accessId: string, channel: string, id: string): Promise<Result<boolean>> {
    return this.http
      .apiw<boolean>("PUT", "/notification/" + encodeURIComponent(id) + "/read", { query: { accessId, channel } })
      .then((response) => requireData(response, "标记通知已读"));
  }
}
