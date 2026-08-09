package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.TrackBehavior;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;

public class UserverTrackingOperation {
    private final UserverContext context;

    public UserverTrackingOperation(UserverContext context) {
        this.context = context;
    }

    public Result<Void> track(String key) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient()
                .track(credential.getId(), context.authHeaders(), new TrackBehavior(key))
                .toResult("记录行为");
    }
}
