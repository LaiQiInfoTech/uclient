package dev.w0fv1.uclient;

import dev.w0fv1.uclient.operation.UserverMailOperation;
import dev.w0fv1.uclient.value.UserverMailData;
import java.util.List;

public final class Umailbox {
    private final UserverMailOperation operations;
    private final long id;

    Umailbox(UserverMailOperation operations, long id) {
        if (id <= 0) throw new IllegalArgumentException("Invalid id");
        this.operations = operations;
        this.id = id;
    }

    public long id() {
        return id;
    }

    public int sync() {
        return operations.syncMailbox(id).orThrow(UserverException::new);
    }

    public List<UserverMailData> messages(int limit) {
        return operations.listMailboxMail(id, limit).orThrow(UserverException::new);
    }

    public void testSmtp() {
        operations.testMailboxSmtp(id).orThrow(UserverException::new);
    }

    public void testImap() {
        operations.testMailboxImap(id).orThrow(UserverException::new);
    }

    public void delete() {
        operations.deleteMailbox(id).orThrow(UserverException::new);
    }
}
