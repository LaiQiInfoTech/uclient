package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverNotificationOperation;
import dev.w0fv1.uclient.value.UserverNotification;
import java.util.List;
import java.util.UUID;

public final class Uinbox {
    private final UserverNotificationOperation notifications;
    private final String accessId;
    private final String channel;

    Uinbox(UserverNotificationOperation notifications, String accessId, String channel) {
        this.notifications = notifications;
        this.accessId = accessId;
        this.channel = channel;
    }

    public List<UserverNotification> list(int offset, int limit) {
        return notifications.inbox(accessId, channel, offset, limit).orThrow(UserverException::new);
    }

    public long unread() {
        return notifications.unread(accessId, channel).orThrow(UserverException::new);
    }

    public boolean read(UUID notificationId) {
        return notifications.read(accessId, channel, notificationId).orThrow(UserverException::new);
    }

    public int readAll() {
        return notifications.readAll(accessId, channel).orThrow(UserverException::new);
    }
}
