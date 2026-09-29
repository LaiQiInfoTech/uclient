import type { UThreadEvent } from './agent.js';

export type UThreadSubscription = {
  url: string;
  expiresAt: string;
  websiteId: number;
  cursor?: number;
  threadUuid: string | null;
  userAccessId: string;
  agentUuid?: string;
};

export class UserverThreadClient {
  static forAgent(options: { baseUrl: string; websiteId: number; secret: string; subscriptionUrl: string; threadUuid?: string | null }): UserverThreadClient;
  constructor(options: { subscription(signal: AbortSignal): Promise<UThreadSubscription> });
  listen(options: {
    checkpoint(subscription: UThreadSubscription): { load(): number | Promise<number>; save(cursor: number): void | Promise<void> };
    receive(event: UThreadEvent, subscription: UThreadSubscription): Promise<void>;
    signal: AbortSignal;
    onError?(error: unknown): void;
    onConnected?(subscription: UThreadSubscription): Promise<void>;
  }): Promise<void>;
}
