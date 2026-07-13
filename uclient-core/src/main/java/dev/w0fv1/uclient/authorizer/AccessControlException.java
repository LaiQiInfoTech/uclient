package dev.w0fv1.uclient.authorizer;

import lombok.Getter;

@Getter
public class AccessControlException extends RuntimeException {
    private final String code;
    private final AccessAuthorizer.AuthResult result;

    public AccessControlException(AccessAuthorizer.AuthResult result) {
        super(switch (result) {
            case NEED_LOGIN -> "请先登录";
            case ACCESS_DENIED -> "没有权限访问";
            case EXPIRED -> "登录已经过期, 请重新登录";
            case INVALID -> "账号状态异常";
            default -> "意外异常";
        });
        this.result = result;
        this.code = switch (result) {
            case NEED_LOGIN -> "needLogin";
            case ACCESS_DENIED -> "accessDenied";
            case EXPIRED -> "expired";
            case INVALID -> "userStatusError";
            default -> "unexpectedError";
        };
    }
}



