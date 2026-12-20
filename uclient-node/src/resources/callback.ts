import type { UserverConfig } from "../config.js";
import type { Result } from "../result.js";
import { failure, success } from "../result.js";

import { UserverPushConnection } from "../push.js";

export type UserverListener<T> = (data: T, id: string | null) => void | Promise<void>;

export class CallbackResource {
  private readonly listeners = new Map<string, Set<UserverListener<unknown>>>();
  private push?: UserverPushConnection;

  constructor(private readonly config: UserverConfig) {}

  on<T = unknown>(type: string, listener: UserverListener<T>): () => void {
    this.push ??= new UserverPushConnection(
      this.config.origin, String(this.config.websiteId), this.config.authHeaders().Authorization!,
      (type, data, id) => this.dispatch(type, data, id),
    );
    this.push.connect();
    const invoke: UserverListener<unknown> = (data, id) => listener(data as T, id);
    const listeners = this.listeners.get(type) ?? new Set<UserverListener<unknown>>();
    this.listeners.set(type, listeners);
    listeners.add(invoke);
    return () => {
      if (!listeners.delete(invoke) || listeners.size) return;
      this.listeners.delete(type);
      if (!this.listeners.size) this.push?.close();
    };
  }

  async handle(type: string, request: Request): Promise<Response> {
    if (request.method !== "POST") return new Response("method not allowed", { status: 405 });
    if (this.authenticate(request.headers.get("Website-Uuid"), request.headers.get("Website-Secret")).isf) {
      return new Response("forbidden", { status: 403 });
    }
    if (!this.listeners.has(type)) return new Response("callback not configured", { status: 404 });
    let data: unknown;
    try {
      data = await request.json();
    } catch {
      return new Response("invalid JSON", { status: 400 });
    }
    try {
      await this.dispatch(type, data, request.headers.get("X-Userver-Event-Id"));
      return new Response("success");
    } catch (error) {
      console.error("Userver callback failed", error);
      return new Response("callback failed", { status: 500 });
    }
  }

  private async dispatch(type: string, data: unknown, id: string | null): Promise<boolean> {
    const listeners = this.listeners.get(type);
    if (!listeners) return false;
    const failures: unknown[] = [];
    for (const listener of Array.from(listeners)) {
      try {
        await listener(data, id);
      } catch (error) {
        failures.push(error);
      }
    }
    if (failures.length) throw new AggregateError(failures, "Userver listeners failed");
    return true;
  }

  authenticate(uuid: string | null | undefined, secret: string | null | undefined): Result<null> {
    if (!uuid || !uuid.trim()) {
      return failure("-1", "missing header: Website-Uuid");
    }
    if (!secret || !secret.trim()) {
      return failure("-1", "missing header: Website-Secret");
    }
    if (uuid !== this.config.website.uuid) {
      return failure("-1", "invalid Website-Uuid");
    }
    if (secret !== this.config.website.secret) {
      return failure("-1", "invalid Website-Secret");
    }
    return success(null);
  }
}
