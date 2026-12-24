import type { HttpClient } from "../http.js";
import type { Result } from "../result.js";
import { failure, requireData, toResult } from "../result.js";
import { AuthType, Role } from "../types/enums.js";
import type {
  CreateUserverUser,
  LoginData,
  UserverAuthorization,
  UserverLoginData,
  UserverUserInfo,
} from "../types/user.js";

export class UserResource {
  constructor(private readonly http: HttpClient) {}

  getUserInfo(accessId: string): Promise<Result<UserverUserInfo>> {
    return this.http
      .apiw<UserverUserInfo>("GET", "/identity/user/" + encodeURIComponent(accessId) + "/info")
      .then((response) => requireData(response, "获取用户信息"));
  }

  listUserInfo(accessIds: string[]): Promise<Result<UserverUserInfo[]>> {
    return this.http
      .apiw<UserverUserInfo[]>("POST", "/identity/user/info/list", { body: accessIds })
      .then((response) => requireData(response, "批量获取用户信息"));
  }

  authorize(accessId: string): Promise<Result<UserverAuthorization>> {
    return this.http
      .apiw<UserverAuthorization>("GET", "/identity/user/" + encodeURIComponent(accessId) + "/login")
      .then((response) => requireData(response, "站点用户授权"));
  }

  login(login: LoginData): Promise<Result<UserverLoginData>> {
    return this.http
      .apiw<UserverLoginData>("POST", "/identity/login", { body: login })
      .then((response) => requireData(response, "登录"));
  }

  loginByPassword(account: string, password: string): Promise<Result<UserverLoginData>> {
    return this.login({ account, password, authType: AuthType.PASSWORD });
  }

  loginByToken(token: string): Promise<Result<UserverLoginData>> {
    return this.login({ token, authType: AuthType.TOKEN });
  }

  loginByWebsiteAccessToken(token: string): Promise<Result<UserverLoginData>> {
    return this.login({ token, authType: AuthType.WEBSITE_ACCESS_TOKEN });
  }

  loginByCode(account: string, code: string): Promise<Result<UserverLoginData>> {
    return this.login({ account, code, authType: AuthType.CODE });
  }

  loginById(userId: number): Promise<Result<UserverLoginData>> {
    return this.login({ userId, authType: AuthType.ID });
  }

  loginByWechat(code: string, state?: string | null): Promise<Result<UserverLoginData>> {
    return this.login({ code, state, authType: AuthType.WECHAT });
  }

  loginByQq(code: string, state?: string | null): Promise<Result<UserverLoginData>> {
    return this.login({ code, state, authType: AuthType.QQ });
  }

  async loginByBasicAuthorization(authorization: string): Promise<Result<UserverLoginData>> {
    const credentials = parseBasicAuthorization(authorization);
    if (credentials.isf) {
      return failure(credentials.code, credentials.msg);
    }
    return this.login(credentials.data as LoginData);
  }

  createUser(create: CreateUserverUser): Promise<Result<UserverLoginData>> {
    return this.http
      .apiw<UserverLoginData>("POST", "/identity/user", { body: create })
      .then((response) => requireData(response, "创建用户"));
  }

  getUserByUsername(username: string): Promise<Result<UserverUserInfo>> {
    return this.http
      .apiw<UserverUserInfo>("GET", "/identity/user/username/" + encodeURIComponent(username))
      .then((response) => requireData(response, "读取用户"));
  }

  updateUserRoles(accessId: string, roles: Role[]): Promise<Result<null>> {
    return this.http
      .apiw<null>("POST", "/identity/user/" + encodeURIComponent(accessId) + "/role", { body: { roles } })
      .then((response) => toResult(response, "设置网站用户角色"));
  }
}

export function parseBasicAuthorization(authorization: string): Result<LoginData> {
  const value = typeof authorization === "string" ? authorization.trim() : "";
  if (!value) {
    return failure("-1", "认证信息不能为空");
  }
  const separator = value.indexOf(" ");
  if (separator < 0 || value.slice(0, separator).toLowerCase() !== "basic") {
    return failure("-1", "认证信息格式错误");
  }
  let credential: string;
  try {
    credential = Buffer.from(value.slice(separator + 1).trim(), "base64").toString("utf8");
  } catch {
    return failure("-1", "认证信息格式错误");
  }
  const colon = credential.indexOf(":");
  if (colon < 0) {
    return failure("-1", "认证信息格式错误");
  }
  const account = credential.slice(0, colon).trim();
  const password = credential.slice(colon + 1).trim();
  if (!account) {
    return failure("-1", "账号不能为空");
  }
  if (!password) {
    return failure("-1", "密码不能为空");
  }
  return {
    code: "1",
    msg: "no error",
    data: { account, password, authType: AuthType.PASSWORD },
    isf: false,
  };
}
