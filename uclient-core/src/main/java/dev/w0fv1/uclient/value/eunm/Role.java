package dev.w0fv1.uclient.value.eunm;

import jdk.jfr.Description;

@Description("角色类型")
public enum Role {
    ANONYMOUS,
    USER,
    ADMIN,
    SYSTEM;

    public int getTrustLevel() {
        return switch (this) {
            case ANONYMOUS -> 0;
            case USER -> 10;
            case ADMIN -> 50;
            case SYSTEM -> 100;
        };
    }
}



