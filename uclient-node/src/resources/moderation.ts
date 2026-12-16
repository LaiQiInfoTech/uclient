import type { HttpClient } from "../http.js";
import { toResult, type Result } from "../result.js";
import type { CallbackResource } from "./callback.js";

export type ModerationKind = "TEXT" | "IMAGE";
export type ModerationRisk = "NONE" | "LOW" | "MEDIUM" | "HIGH";

export interface ModerationResult {
  index: number;
  riskLevel: ModerationRisk | null;
  labels: string[];
  error: string | null;
}

export interface ModerationCompleted {
  jobId: string;
  businessId: string | null;
  kind: ModerationKind;
  results: ModerationResult[];
}

type ModerationHandler = (event: ModerationCompleted, item: ModerationResult) => void | Promise<void>;

export interface ModerationListener {
  onViolation: ModerationHandler;
  onPass: ModerationHandler;
  onFailure: ModerationHandler;
}

const riskOrder: Record<ModerationRisk, number> = {NONE: 0, LOW: 1, MEDIUM: 2, HIGH: 3};

export class ModerationResource {
  constructor(private readonly http: HttpClient, private readonly callback: CallbackResource) {}

  check(kind: ModerationKind, items: string[]): Promise<Result<ModerationResult[]>> {
    return this.http.apiw<ModerationResult[]>("POST", "/moderation/check", {body: {kind, items, businessId: null}})
      .then(response => toResult(response, "审核内容"));
  }

  push(kind: ModerationKind, items: string[], businessId: string | null = null): Promise<Result<string>> {
    return this.http.apiw<string>("POST", "/moderation/push", {body: {kind, items, businessId}})
      .then(response => toResult(response, "提交审核"));
  }

  listen(threshold: ModerationRisk, listener: ModerationListener): () => void {
    return this.callback.on<ModerationCompleted>("moderation-completed", async event => {
      const failures: unknown[] = [];
      for (const item of event.results) {
        try {
          if (item.error != null || item.riskLevel == null) {
            await listener.onFailure(event, item);
          } else if (item.riskLevel !== "NONE" && riskOrder[item.riskLevel] >= riskOrder[threshold]) {
            await listener.onViolation(event, item);
          } else {
            await listener.onPass(event, item);
          }
        } catch (error) {
          failures.push(error);
        }
      }
      if (failures.length) throw new AggregateError(failures, "Moderation listener failed");
    });
  }
}
