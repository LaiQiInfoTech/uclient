import type { HttpClient } from "../http.js";
import type { RequestOptions } from "../http.js";
import type { Result } from "../result.js";
import { failure, requireData, toResult } from "../result.js";
import type {
  AuthorizeUserAgent,
  CreateUserAgent,
  CreatedUserAgent,
  UserAgentData,
  UserAgentIdentity,
} from "../types/agent.js";

export class AgentResource {
  constructor(private readonly http: HttpClient) {}

  create(userAccessId: string, request: CreateUserAgent): Promise<Result<CreatedUserAgent>> {
    return this.withUser(userAccessId, (options) =>
      this.http
        .apiw<CreatedUserAgent>("POST", "/identity/agent", { ...options, body: request })
        .then((response) => requireData(response, "创建 Agent")),
    );
  }

  list(userAccessId: string): Promise<Result<UserAgentData[]>> {
    return this.withUser(userAccessId, (options) =>
      this.http
        .apiw<UserAgentData[]>("GET", "/identity/agent", options)
        .then((response) => requireData(response, "查询 Agent")),
    );
  }

  authorize(userAccessId: string, uuid: string, request: AuthorizeUserAgent): Promise<Result<CreatedUserAgent>> {
    return this.withUser(userAccessId, (options) =>
      this.http
        .apiw<CreatedUserAgent>("PUT", "/identity/agent/" + encodeURIComponent(uuid) + "/authorization", {
          ...options,
          body: request,
        })
        .then((response) => requireData(response, "授权 Agent")),
    );
  }

  revoke(userAccessId: string, uuid: string): Promise<Result<null>> {
    return this.withUser(userAccessId, (options) =>
      this.http
        .apiw<null>("DELETE", "/identity/agent/" + encodeURIComponent(uuid), options)
        .then((response) => toResult(response, "撤销 Agent 授权")),
    );
  }

  authenticate(authorization: string): Promise<Result<UserAgentIdentity>> {
    const token = /^Bearer (\S+)$/i.exec(authorization)?.[1];
    if (!token) {
      return Promise.resolve(failure("-1", "认证凭据格式错误"));
    }
    return this.http
      .apiw<UserAgentIdentity>("POST", "/identity/agent/authenticate", { body: { token } })
      .then((response) => requireData(response, "认证 Agent"));
  }

  private withUser<T>(
    userAccessId: string,
    run: (options: RequestOptions) => Promise<Result<T>>,
  ): Promise<Result<T>> {
    const value = userAccessId?.trim();
    if (!value) {
      return Promise.resolve(failure("-1", "认证凭据不能为空"));
    }
    return run({ headers: { "User-Access-Id": value } });
  }
}
