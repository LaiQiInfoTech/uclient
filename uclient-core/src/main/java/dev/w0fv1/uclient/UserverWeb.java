package dev.w0fv1.uclient;

import dev.w0fv1.uclient.value.ResponseAttachment;
import java.util.List;

public interface UserverWeb {
    String name();
    String apiPrefix();
    String callbackPathPrefix();
    String publicUserverOrigin();
    String buildLoginLink(String fallbackOrigin, String redirect);
    String buildAccountLink(String fallbackOrigin, String redirect);
    void invalidateUserInfo(String accessId);
    void addAtt(String accessId, ResponseAttachment attachment);
    List<ResponseAttachment> takeAtt(String accessId);
    UserverWeb addExcludeContentLogPath(String pathPattern);
    boolean isContentLogPathExcluded(String path);
}
