import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { toResult } from "../result.js";
import type { CreateEventLog, CreateHttpContentLog } from "../types/log.js";

export class EventLogResource {
  constructor(private readonly http: HttpClient) {}

  create(log: CreateEventLog): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/event-log", { body: log })
      .then((response) => toResult(response, "创建事件日志"));
  }
}

export class HttpContentLogResource {
  constructor(private readonly http: HttpClient) {}

  create(log: CreateHttpContentLog): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/event-log/http-content-log", { body: log })
      .then((response) => toResult(response, "创建HTTP内容日志"));
  }
}

export class TrackingResource {
  constructor(private readonly http: HttpClient) {}

  track(key: string): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/counter/track", { body: { key } })
      .then((response) => toResult(response, "记录行为"));
  }
}
