package dev.w0fv1.uclient.value.eunm;

import jdk.jfr.Description;

@Description("认证类型")
public enum AuthType {
    ID,
    PASSWORD,
    TOKEN,
    CODE,
    WECHAT,
    WECHAT_MINIAPP,
    WECHAT_OPEN_ID,
    QQ,
    QQ_ANDROID,
    WEBSITE_ACCESS_TOKEN;

    public String getValue() {
        return name();
    }
}




