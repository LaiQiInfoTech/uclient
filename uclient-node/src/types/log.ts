export interface CreateEventLog {
  title: string | null;
  logs: string[] | null;
}

export interface TrackBehavior {
  key: string;
}

export interface CreateHttpContentLog {
  traceId?: string | null;
  method: string;
  path: string;
  query?: string | null;
  sourceIp?: string | null;
  sourcePort?: number | null;
  targetHost?: string | null;
  targetPort?: number | null;
  requestContentType?: string | null;
  requestBody?: string | null;
  requestSize?: number | null;
  requestSha256?: string | null;
  responseStatus?: number | null;
  responseContentType?: string | null;
  responseBody?: string | null;
  responseSize?: number | null;
  responseSha256?: string | null;
  durationMillis?: number | null;
  occurredAt?: string | null;
}
