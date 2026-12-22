package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAiConnection;
import dev.w0fv1.uclient.value.UserverAiUsage;

import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Objects;

public final class UserverAiOperation {
    private final UserverContext context;

    public UserverAiOperation(UserverContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public Result<UserverAiConnection> connection() {
        return context.userverApiClient().getAiConnection(context.websiteCredential().getId(), context.authHeaders())
                .requireData("获取站点 AI 连接配置");
    }

    public Result<UserverAiUsage> usage() {
        return usage(null);
    }

    public Result<UserverAiUsage> usageThisMonth() {
        return usage(YearMonth.now(ZoneId.of("Asia/Shanghai")));
    }

    public Result<UserverAiUsage> usage(YearMonth month) {
        return context.userverApiClient().getAiUsage(context.websiteCredential().getId(), context.authHeaders(), month)
                .requireData("查询站点 AI 用量");
    }
}
