package cn.firco.uclient.operation;

import cn.firco.base.Result;
import cn.firco.uclient.dto.CreateHttpContentLog;
import cn.firco.uclient.value.UserverWebsiteCredential;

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
