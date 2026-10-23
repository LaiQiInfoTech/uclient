import type { AgentPermission } from "./enums.js";

export interface UserAgentData {
  uuid: string;
  name: string;
  enabled: boolean;
  permission: AgentPermission;
  createdTime: string;
}

export interface CreatedUserAgent {
  agent: UserAgentData;
  secret: string;
}

export interface UserAgentIdentity {
  uuid: string;
  ownerAccessId: string;
  websiteId: number;
  name: string;
  permission: AgentPermission;
}

export interface UserAgentConnection {
  baseUrl: string;
  websiteId: number;
  mcpUrl: string;
  subscriptionUrl: string;
}

export interface CreateUserAgent {
  name: string;
  permission: AgentPermission;
}

export interface AuthorizeUserAgent {
  permission: AgentPermission;
}
