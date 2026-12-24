package cn.firco.uclient.operation;

import cn.firco.base.Result;
import cn.firco.uclient.dto.TrackBehavior;
import cn.firco.uclient.value.UserverWebsiteCredential;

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
