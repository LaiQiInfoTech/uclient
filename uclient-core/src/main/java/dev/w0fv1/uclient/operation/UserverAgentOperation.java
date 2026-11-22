package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateUserAgent;
import dev.w0fv1.uclient.dto.AuthorizeUserAgent;
import dev.w0fv1.uclient.value.CreatedUserAgent;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserAgentData;
import dev.w0fv1.uclient.value.UserAgentIdentity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class UserverAgentOperation {
    private final UserverContext context;

    public UserverAgentOperation(UserverContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public Result<CreatedUserAgent> create(String userAccessId, CreateUserAgent request) {
        return context.userverApiClient().createAgent(context.websiteCredential().getId(),
                headers("User-Access-Id", userAccessId), request).requireData("创建 Agent");
    }

    public Result<List<UserAgentData>> list(String userAccessId) {
        return context.userverApiClient().listAgents(context.websiteCredential().getId(),
                headers("User-Access-Id", userAccessId)).requireData("查询 Agent");
    }

    public Result<CreatedUserAgent> authorize(String userAccessId, String uuid, AuthorizeUserAgent request) {
        return context.userverApiClient().authorizeAgent(context.websiteCredential().getId(),
                headers("User-Access-Id", userAccessId), uuid, request).requireData("授权 Agent");
    }

    public Result<Void> revoke(String userAccessId, String uuid) {
        return context.userverApiClient().revokeAgent(context.websiteCredential().getId(),
                headers("User-Access-Id", userAccessId), uuid).toResult("撤销 Agent 授权");
    }

    public Result<UserAgentIdentity> authenticate(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                || authorization.substring(7).isBlank()) {
            return Result.fail("认证凭据格式错误");
        }
        return context.userverApiClient().authenticateAgent(context.websiteCredential().getId(),
                context.authHeaders(), authorization.substring(7)).requireData("认证 Agent");
    }

    private Map<String, String> headers(String name, String authorization) {
        if (authorization == null || authorization.isBlank()) {
            throw new IllegalArgumentException("认证凭据不能为空");
        }
        LinkedHashMap<String, String> headers = new LinkedHashMap<>(context.authHeaders());
        headers.put(name, authorization);
        return headers;
    }
}
