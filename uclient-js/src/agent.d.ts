export type UserAgentIdentity = { uuid: string; ownerAccessId: string; websiteId: number; name: string; permission: 'READ_ONLY' | 'READ_WRITE' };
export type UThreadEvent = { cursor: number; type: string; threadUuid: string; messageUuid?: string; actorAccessId?: string; actorAgentUuid?: string; createdTime: string };
export type UThreadAttachment = { id: number; originalFilename: string; filename: string; url: string | null; mimeType: string; size: number };
export type UThreadMessage = { uuid: string; content: string; agentUuid?: string; files: UThreadAttachment[]; images: UThreadAttachment[] };
export type UThread = { uuid: string; title: string; content: string };
export class UserverAgentClient {
  constructor(config: { baseUrl: string; websiteId: number; secret: string; fetch?: typeof fetch });
  me(signal?: AbortSignal): Promise<UserAgentIdentity>;
  threads(options?: { page?: number; size?: number; sectionUuid?: string }, signal?: AbortSignal): Promise<{ threadList: UThread[] }>;
  thread(uuid: string, signal?: AbortSignal): Promise<UThread>;
  messages(uuid: string, options?: { page?: number; size?: number }, signal?: AbortSignal): Promise<{ messageList: UThreadMessage[] }>;
  message(uuid: string, messageUuid: string, signal?: AbortSignal): Promise<UThreadMessage>;
  events(uuid: string, after?: number, signal?: AbortSignal): Promise<UThreadEvent[]>;
}
