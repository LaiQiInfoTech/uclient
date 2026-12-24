package cn.firco.uclient;

import cn.firco.uclient.dto.CreateUThreadMessage;
import cn.firco.uclient.dto.UpdateUThread;
import cn.firco.uclient.operation.UserverThreadOperation;
import cn.firco.uclient.value.UThreadData;
import cn.firco.uclient.value.UThreadMessagePage;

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
