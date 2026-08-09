package dev.w0fv1.uclient.value.eunm;

import jdk.jfr.Description;

@Description("角色类型")
public enum Role {
    ANONYMOUS,
    USER,
    ADMIN,
    SYSTEM;

    public boolean grants(Role requiredRole) {
        return this == requiredRole || this == ADMIN && requiredRole == USER;
    }
}



