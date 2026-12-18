import type { UserverConfig } from "./config.js";
import type { IResponse } from "./result.js";
import { WEB_SUCCESS_CODE } from "./result.js";

export type HttpMethod = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

export type QueryValue = string | number | boolean | null | undefined;

export interface RequestOptions {
  query?: Record<string, QueryValue>;
  body?: unknown;
  headers?: Record<string, string>;
  signal?: AbortSignal;
}

export interface BinaryUpload {
  url: string;
  body: ArrayBuffer | Uint8Array | Blob | string;
  contentType?: string | null;
  signal?: AbortSignal;
}

const JSON_CONTENT_TYPE = "application/json; charset=utf-8";

export class HttpClient {
  readonly config: UserverConfig;

  constructor(config: UserverConfig) {
    this.config = config;
  }

  apiw<T>(method: HttpMethod, path: string, options: RequestOptions = {}): Promise<IResponse<T>> {
    const url = this.config.apiwUrl + "/w/" + this.config.websiteId + normalizePath(path);
    return this.request<T>(method, url, options, this.config.authHeaders());
  }

  api<T>(method: HttpMethod, path: string, options: RequestOptions = {}): Promise<IResponse<T>> {
    return this.request<T>(method, this.config.origin + "/api" + normalizePath(path), options, this.config.authHeaders());
  }

  apim<T>(method: HttpMethod, path: string, options: RequestOptions = {}): Promise<IResponse<T>> {
    return this.request<T>(method, this.config.apimUrl + normalizePath(path), options, {});
  }

  async upload(input: BinaryUpload): Promise<IResponse<null>> {
    const headers: Record<string, string> = {};
    if (input.contentType) {
      headers["Content-Type"] = input.contentType;
    }
    try {
      const response = await this.config.fetch(input.url, {
        method: "PUT",
        headers,
        body: input.body,
        signal: this.signal(input.signal),
      });
      if (!response.ok) {
        return envelopeFailure(String(response.status), response.statusText || "upload failed");
      }
      return { code: WEB_SUCCESS_CODE, msg: "no error", data: null, isf: false, att: [] };
    } catch (error) {
      return envelopeFailure("HTTP_ERROR", errorMessage(error));
    }
  }

  private async request<T>(
    method: HttpMethod,
    url: string,
    options: RequestOptions,
    baseHeaders: Record<string, string>,
  ): Promise<IResponse<T>> {
    const target = new URL(url);
    appendQuery(target, options.query);
    const headers: Record<string, string> = {
      Accept: "application/json",
      ...baseHeaders,
      ...(options.headers ?? {}),
    };
    const hasBody = options.body !== undefined;
    if (method !== "GET") {
      headers["Content-Type"] = JSON_CONTENT_TYPE;
    }
    try {
      const response = await this.config.fetch(target, {
        method,
        headers,
        body: hasBody ? JSON.stringify(options.body) : undefined,
        signal: this.signal(options.signal),
      });
      const text = await response.text();
      if (!text.trim()) {
        if (response.ok) {
          return { code: WEB_SUCCESS_CODE, msg: "no error", data: null as T, isf: false, att: [] };
        }
        return envelopeFailure(String(response.status), response.statusText || "request failed");
      }
      const parsed = parseEnvelope<T>(text);
      if (!parsed) {
        return envelopeFailure("INVALID_RESPONSE", "userver response is not valid");
      }
      if (!response.ok && !parsed.isf) {
        return envelopeFailure(String(response.status), response.statusText || "request failed");
      }
      return parsed;
    } catch (error) {
      return envelopeFailure("HTTP_ERROR", errorMessage(error));
    }
  }

  private signal(signal: AbortSignal | undefined): AbortSignal {
    const timeout = AbortSignal.timeout(this.config.timeoutMs);
    return signal ? AbortSignal.any([signal, timeout]) : timeout;
  }
}

function envelopeFailure<T>(code: string, msg: string): IResponse<T> {
  return { code, msg, data: null as T, isf: true, att: [] };
}

function parseEnvelope<T>(text: string): IResponse<T> | null {
  let value: unknown;
  try {
    value = JSON.parse(text);
  } catch {
    return null;
  }
  if (!value || typeof value !== "object" || Array.isArray(value)) {
    return null;
  }
  const envelope = value as Partial<IResponse<T>>;
  if (typeof envelope.code !== "string" || typeof envelope.msg !== "string" || typeof envelope.isf !== "boolean") {
    return null;
  }
  return {
    code: envelope.code,
    msg: envelope.msg,
    data: envelope.data as T,
    isf: envelope.isf,
    att: Array.isArray(envelope.att) ? envelope.att : [],
  };
}

function normalizePath(path: string): string {
  return path.startsWith("/") ? path : "/" + path;
}

function appendQuery(url: URL, query: Record<string, QueryValue> | undefined): void {
  if (!query) {
    return;
  }
  for (const [key, value] of Object.entries(query)) {
    if (value === undefined || value === null) {
      continue;
    }
    url.searchParams.set(key, String(value));
  }
}

function errorMessage(error: unknown): string {
  if (error instanceof Error) {
    return error.message;
  }
  return String(error);
}
