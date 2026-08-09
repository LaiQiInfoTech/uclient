package dev.w0fv1.uclient.authorizer;

import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;

public class AccessAuthorizer {
    public enum AuthResult {
        PASS,
        NEED_LOGIN,
        ACCESS_DENIED,
        EXPIRED,
        INVALID
    }

    public AuthResult authorize(AccessAuth auth, Role needRole) {
        if (auth == null || needRole == null) {
            return AuthResult.INVALID;
        }

        if (auth.getStatus() == AuthStatus.EXPIRED) {
            return AuthResult.EXPIRED;
        }
        if (auth.getStatus() == AuthStatus.INVALID) {
            return AuthResult.INVALID;
        }

        if (needRole == Role.ANONYMOUS) {
            return AuthResult.PASS;
        }

        boolean isAnon = auth.isAnonymous();

        if (isAnon) {
            return AuthResult.NEED_LOGIN;
        }

        if (auth.getRoles().stream().noneMatch(role -> role.grants(needRole))) {
            return AuthResult.ACCESS_DENIED;
        }
        return AuthResult.PASS;
    }
}



