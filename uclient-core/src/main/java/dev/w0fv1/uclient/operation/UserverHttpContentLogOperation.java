package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

public final class UserverHttpContentLogOperation {
    private final UserverContext context;

    public UserverHttpContentLogOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> create(CreateHttpContentLog log) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient()
                .createHttpContentLog(credential.getId(), context.authHeaders(), log)
                .toResult("创建HTTP内容日志");
    }
}
