import type { AuthStatus, AuthType, Gender, Role } from "./enums.js";

export interface UserverUserInfo {
  version?: number;
  uuid: string | null;
  accessId: string;
  username: string;
  avatar: string | null;
  nickname: string | null;
  gender: Gender | null;
  email: string | null;
  phone: string | null;
}

export interface UserverAccessToken {
  roles: Role[];
  accessToken: string;
  expiration: number | null;
}

export interface UserverAuthorization {
  user: UserverUserInfo;
  userverAccessToken: UserverAccessToken;
}

export interface UserverLoginData {
  user: UserverUserInfo;
  token: string | null;
  expiration: number | null;
}

export interface LoginData {
  account?: string | null;
  password?: string | null;
  authType: AuthType;
  code?: string | null;
  appId?: string | null;
  token?: string | null;
  userId?: number | null;
  state?: string | null;
  sessionId?: string | null;
}

export interface CreateUserverUser {
  username: string;
  password: string;
  nickname?: string | null;
  email?: string | null;
  phone?: string | null;
}

export interface UpdateWebsiteUserRoles {
  roles: Role[];
}

export interface AccessAuth {
  accessId: string;
  deviceId?: string | null;
  roles: Role[];
  status: AuthStatus;
  expiresAt?: string | null;
}
