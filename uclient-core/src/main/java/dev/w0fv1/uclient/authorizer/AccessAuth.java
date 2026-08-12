package dev.w0fv1.uclient.authorizer;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import dev.w0fv1.uclient.value.UserverAuthorization;
import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.time.OffsetDateTime;

@Data
@ToString
@NoArgsConstructor
public class AccessAuth {
    private static final String ANONYMOUS_ACCESS_ID = "anonymous";
    private static final int MAX_DEVICE_ID_LENGTH = 256;
    private String accessId;
    private String deviceId;
    private Role[] roles;
    private AuthStatus status = AuthStatus.NORMAL;
    private OffsetDateTime expiresAt;

    public <E> AccessAuth(String number, Set<E> user, AuthStatus authStatus) {
        this.accessId = number;
        this.roles = user.toArray(Role[]::new);
        this.status = authStatus;
    }


    public String[] getRolesStr() {
        if (roles == null) {
            return null;
        }
        return Arrays.stream(roles).map(Role::name).toArray(String[]::new);
    }

    public void setRoleNames(String[] roles) {
        this.roles = Arrays.stream(roles).map(Role::valueOf).toArray(Role[]::new);
    }

    public void setRoles(Role[] roles) {
        this.roles = roles;
    }

    public void setDeviceId(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) {
            this.deviceId = null;
            return;
        }
        String normalizedDeviceId = deviceId.trim();
        if (normalizedDeviceId.length() > MAX_DEVICE_ID_LENGTH) {
            this.deviceId = null;
            return;
        }
        this.deviceId = normalizedDeviceId;
    }

    public List<Role> getRoles() {
        if (roles == null) {
            return new ArrayList<>();
        }
        return Arrays.asList(roles);
    }


    public static AccessAuth AnonymousAccessAuth() {
        return AnonymousAccessAuth(ANONYMOUS_ACCESS_ID);
    }

    public static AccessAuth AnonymousAccessAuth(String accessId) {
        AccessAuth invalidAccessAuth = new AccessAuth();
        invalidAccessAuth.setAccessId(accessId == null || accessId.isBlank() ? ANONYMOUS_ACCESS_ID : accessId);
        invalidAccessAuth.setRoles(new Role[]{Role.ANONYMOUS});
        invalidAccessAuth.setStatus(AuthStatus.NORMAL);
        return invalidAccessAuth;
    }

    public static AccessAuth SystemAccessAuth() {
        return new AccessAuth("system", Set.of(Role.SYSTEM), AuthStatus.NORMAL);
    }

    public boolean isAnonymous() {
        return getRoles().contains(Role.ANONYMOUS);
    }

    public boolean isAuthenticatedUser() {
        return !isAnonymous() && accessId != null && !accessId.isBlank();
    }

    public boolean hasRole(Role role) {
        return getRoles().contains(role);
    }

    public AccessAuth(UserverAuthorization userverAuthorization) {
        this.accessId = userverAuthorization.getUser().getAccessId();
        this.roles = userverAuthorization.getUserverAccessToken().getRoles();
    }
}



