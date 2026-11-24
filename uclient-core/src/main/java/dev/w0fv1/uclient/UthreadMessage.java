package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverThreadOperation;
import dev.w0fv1.uclient.value.UThreadMessageData;
import dev.w0fv1.uclient.value.UThreadMessageLikeState;
import dev.w0fv1.uclient.value.eunm.Status;

public final class UthreadMessage {
    private final UserverThreadOperation threads;
    private final String threadUuid;
    private final String uuid;

    UthreadMessage(UserverThreadOperation threads, String threadUuid, String uuid) {
        if (uuid == null || uuid.isBlank()) throw new IllegalArgumentException("message uuid is required");
        this.threads = threads;
        this.threadUuid = threadUuid;
        this.uuid = uuid;
    }

    public String uuid() {
        return uuid;
    }

    public UThreadMessageLikeState setLiked(String accessId, boolean liked) {
        return threads.setUThreadMessageLike(threadUuid, uuid, accessId, liked).orThrow(UserverException::new);
    }

    public UThreadMessageData updateStatus(Status status) {
        return threads.updateUThreadMessageStatus(uuid, status).orThrow(UserverException::new);
    }
}
