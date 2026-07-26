package dev.w0fv1.uclient.value.eunm;

import jdk.jfr.Description;

@Description("认证状态")
public enum AuthStatus {
    NORMAL,
    BANNED,
    EXPIRED,
    INVALID;

    public Boolean isNormal() {
        return this.equals(NORMAL);
    }

    public Boolean isNonNormal() {
        return !this.equals(NORMAL);
    }
}




