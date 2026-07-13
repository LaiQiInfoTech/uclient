package dev.w0fv1.uclient.value.eunm;

import jdk.jfr.Description;

@Description("认证状态")
public enum AuthStatus {
    NORMAL,
    BANNED,
    EXPIRED,
    INVALID,
    NEED_REFRESH;

    public Boolean isNormal() {
        return this.equals(NORMAL) || this.equals(NEED_REFRESH);
    }

    public Boolean isNonNormal() {
        return !this.equals(NORMAL) && !this.equals(NEED_REFRESH);
    }

    public Boolean needRefresh() {
        return this.equals(NEED_REFRESH);
    }
}




