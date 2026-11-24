package dev.w0fv1.uclient;

import dev.w0fv1.uclient.dto.CreateUThreadMessage;
import dev.w0fv1.uclient.dto.UpdateUThread;
import dev.w0fv1.uclient.operation.UserverThreadOperation;
import dev.w0fv1.uclient.value.UThreadData;
import dev.w0fv1.uclient.value.UThreadMessagePage;

public final class Uthread {
    private final UserverThreadOperation threads;
    private final String uuid;

    Uthread(UserverThreadOperation threads, String uuid) {
        if (uuid == null || uuid.isBlank()) throw new IllegalArgumentException("thread uuid is required");
        this.threads = threads;
        this.uuid = uuid;
    }

    public String uuid() {
        return uuid;
    }

    public UThreadData details() {
        return threads.getUThread(uuid).orThrow(UserverException::new);
    }

    public UThreadData updateTitle(String title) {
        UpdateUThread patch = new UpdateUThread();
        patch.setTitle(java.util.Objects.requireNonNull(title));
        return threads.updateUThread(uuid, patch).orThrow(UserverException::new);
    }

    public UthreadMessage reply(CreateUThreadMessage input) {
        String id = threads.createUThreadMessage(uuid, input).orThrow(UserverException::new).getUuid();
        return new UthreadMessage(threads, uuid, id);
    }

    public UThreadMessagePage messages(String viewerAccessId, int page, int size) {
        return threads.listUThreadMessage(uuid, viewerAccessId, page, size).orThrow(UserverException::new);
    }

    public UThreadData close() {
        return threads.closeUThread(uuid).orThrow(UserverException::new);
    }
}
