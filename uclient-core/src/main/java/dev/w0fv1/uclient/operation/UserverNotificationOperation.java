package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.SendNotification;
import dev.w0fv1.uclient.dto.RegisterNotificationDevice;
import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverNotification;

import java.util.List;
import java.util.UUID;

public class UserverNotificationOperation {
    private final UserverContext context;

    public UserverNotificationOperation(UserverContext context) {
        this.context = context;
    }

    public Result<UUID> send(SendNotification notification) {
        IResponse<UUID> response = context.userverApiClient()
                .sendNotification(context.websiteCredential().getId(), context.authHeaders(), notification);
        if (!response.isFailed() && Userver.NOTIFICATION_SUPPRESSED_CODE.equals(response.getCode())) {
            return new Result<>(response.getCode(), response.getMsg(), response.getData(), false);
        }
        return response.toResult("发送通知");
    }

    public Result<Void> bind(String accessId, RegisterNotificationDevice device) {
        return context.userverApiClient().bindNotificationDevice(context.websiteCredential().getId(), context.authHeaders(), accessId, device)
                .toResult("绑定通知设备");
    }

    public Result<Boolean> disable(String accessId, String application, String installation) {
        return context.userverApiClient().disableNotificationDevice(context.websiteCredential().getId(), context.authHeaders(), accessId, application, installation)
                .toResult("停用通知设备");
    }

    public Result<List<UserverNotification>> inbox(String accessId, String channel, int offset, int limit) {
        return context.userverApiClient().notificationInbox(context.websiteCredential().getId(), context.authHeaders(), accessId, channel, offset, limit)
                .toResult("读取通知");
    }

    public Result<Long> unread(String accessId, String channel) {
        return context.userverApiClient().unreadNotifications(context.websiteCredential().getId(), context.authHeaders(), accessId, channel)
                .toResult("读取未读数量");
    }

    public Result<Integer> readAll(String accessId, String channel) {
        return context.userverApiClient().readAllNotifications(context.websiteCredential().getId(), context.authHeaders(), accessId, channel)
                .toResult("全部通知标为已读");
    }

    public Result<Boolean> read(String accessId, String channel, UUID id) {
        return context.userverApiClient().readNotification(context.websiteCredential().getId(), context.authHeaders(), accessId, channel, id)
                .toResult("标记通知已读");
    }
}
