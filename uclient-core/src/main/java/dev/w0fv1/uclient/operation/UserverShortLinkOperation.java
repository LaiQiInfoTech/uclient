package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.dto.CreateShortLink;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.ShortLinkView;

public class UserverShortLinkOperation {
    private final UserverContext context;

    public UserverShortLinkOperation(UserverContext context) {
        this.context = context;
    }

    public Result<ShortLinkView> create(String targetUrl) {
        return context.userverApiClient().createShortLink(context.authHeaders(), new CreateShortLink(targetUrl))
                .requireData("创建短链");
    }
}
