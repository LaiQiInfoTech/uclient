package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

public class UserverCallbackOperation {
    private final UserverContext context;

    public UserverCallbackOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> authenticateCallback(String uuid, String secret) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (uuid == null || uuid.isBlank()) {
            return Result.fail("missing header: Website-Uuid");
        }
        if (secret == null || secret.isBlank()) {
            return Result.fail("missing header: Website-Secret");
        }
        if (!credential.getUuid().equals(uuid)) {
            return Result.fail("invalid Website-Uuid");
        }
        if (!credential.getSecret().equals(secret)) {
            return Result.fail("invalid Website-Secret");
        }

        return Result.success();
    }
}
