package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.SendNotification;
import dev.w0fv1.uclient.dto.RegisterNotificationDevice;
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
        return context.userverApiClient().sendNotification(context.websiteCredential().getId(), context.authHeaders(), notification)
                .toResult("发送通知");
    }

    public Result<Void> bind(String accessId, RegisterNotificationDevice device) {
        return context.userverApiClient().bindNotificationDevice(context.websiteCredential().getId(), context.authHeaders(), accessId, device)
                .toResult("绑定通知设备");
    }

    public Result<Boolean> disable(String accessId, String application, String installation) {
        return context.userverApiClient().disableNotificationDevice(context.websiteCredential().getId(), context.authHeaders(), accessId, application, installation)
                .toResult("停用通知设备");
    }

    public Result<List<UserverNotification>> inbox(String accessId, int offset, int limit) {
        return context.userverApiClient().notificationInbox(context.websiteCredential().getId(), context.authHeaders(), accessId, offset, limit)
                .toResult("读取通知");
    }

    public Result<Long> unread(String accessId) {
        return context.userverApiClient().unreadNotifications(context.websiteCredential().getId(), context.authHeaders(), accessId)
                .toResult("读取未读数量");
    }

    public Result<Integer> readAll(String accessId) {
        return context.userverApiClient().readAllNotifications(context.websiteCredential().getId(), context.authHeaders(), accessId)
                .toResult("全部通知标为已读");
    }

    public Result<Boolean> read(String accessId, UUID id) {
        return context.userverApiClient().readNotification(context.websiteCredential().getId(), context.authHeaders(), accessId, id)
                .toResult("标记通知已读");
    }
}
