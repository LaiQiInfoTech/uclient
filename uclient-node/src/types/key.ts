export interface UserverApiKey {
  uuid: string;
  name: string;
  key: string;
  keyPrefix: string;
  ownerType: "USER" | "WEBSITE" | "USERVER";
  scopeWebsiteUuid: string | null;
  maxPoints: number | null;
  usedPoints: number;
  status: string;
  createdTime: string;
  lastUsedTime: string | null;
  administratorUserId: number | null;
}

export interface CreateApiKey {
  name?: string;
  maxPoints?: number | null;
}
