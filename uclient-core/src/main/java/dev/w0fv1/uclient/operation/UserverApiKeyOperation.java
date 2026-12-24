package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateApiKeyDto;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverApiKey;

import java.util.List;
import java.util.Objects;

public final class UserverApiKeyOperation {
    private final UserverContext context;

    public UserverApiKeyOperation(UserverContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public Result<List<UserverApiKey>> list() {
        return context.userverApiClient().listApiKeys(context.websiteCredential().getId(), context.authHeaders())
                .requireData("读取站点 API Key");
    }

    public Result<UserverApiKey> create(CreateApiKeyDto input) {
        return context.userverApiClient().createApiKey(context.websiteCredential().getId(), context.authHeaders(),
                Objects.requireNonNull(input)).requireData("创建站点 API Key");
    }

    public Result<UserverApiKey> createUser(Long userId, CreateApiKeyDto input) {
        return context.userverApiClient().createUserApiKey(context.websiteCredential().getId(), context.authHeaders(),
                userId, Objects.requireNonNull(input)).requireData("创建用户 API Key");
    }

    public Result<UserverApiKey> rotate(String uuid) {
        return context.userverApiClient().rotateApiKey(context.websiteCredential().getId(), context.authHeaders(), uuid)
                .requireData("轮换站点 API Key");
    }

    public Result<Void> revoke(String uuid) {
        return context.userverApiClient().revokeApiKey(context.websiteCredential().getId(), context.authHeaders(), uuid)
                .toResult("撤销站点 API Key");
    }
}
