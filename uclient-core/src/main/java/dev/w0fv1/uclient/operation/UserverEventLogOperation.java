package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateEventLog;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UserverEventLogOperation {
    private final UserverContext context;

    public UserverEventLogOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> createEventLog(CreateEventLog createEventLog) {
        UserverWebsiteCredential credential = context.websiteCredential();
        Result<Void> result = context.userverApiClient().createEventLog(
                credential.getId(), context.authHeaders(), createEventLog).toResult("创建事件日志");
        if (result.isFailed()) {
            log.warn("Userver 事件日志创建失败 code={} message={}", result.getCode(), result.getMessage(), result.getCause());
        }
        return result;
    }
}
