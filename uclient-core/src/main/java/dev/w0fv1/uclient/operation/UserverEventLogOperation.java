package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateEventLog;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

public class UserverEventLogOperation {
    private final UserverContext context;

    public UserverEventLogOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> createEventLog(CreateEventLog createEventLog) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().createEventLog(
                credential.getId(), context.authHeaders(), createEventLog).toResult("创建事件日志");
    }
}
