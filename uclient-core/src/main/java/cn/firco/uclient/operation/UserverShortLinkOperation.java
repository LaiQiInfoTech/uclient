package cn.firco.uclient.operation;

import cn.firco.base.Result;
import cn.firco.uclient.dto.CreateShortLink;
import cn.firco.uclient.value.ShortLinkView;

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
