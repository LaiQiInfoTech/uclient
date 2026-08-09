package dev.w0fv1.uclient.authorizer;

import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AccessAuthorizerTest {
    private final AccessAuthorizer authorizer = new AccessAuthorizer();

    @Test
    void adminGrantsUserAndAdminAccess() {
        AccessAuth admin = auth(Role.ADMIN);

        assertThat(authorizer.authorize(admin, Role.USER)).isEqualTo(AccessAuthorizer.AuthResult.PASS);
        assertThat(authorizer.authorize(admin, Role.ADMIN)).isEqualTo(AccessAuthorizer.AuthResult.PASS);
    }

    @Test
    void userDoesNotGrantAdminAccess() {
        AccessAuth user = auth(Role.USER);

        assertThat(authorizer.authorize(user, Role.USER)).isEqualTo(AccessAuthorizer.AuthResult.PASS);
        assertThat(authorizer.authorize(user, Role.ADMIN)).isEqualTo(AccessAuthorizer.AuthResult.ACCESS_DENIED);
    }

    @Test
    void systemDoesNotGrantHumanRoles() {
        AccessAuth system = AccessAuth.SystemAccessAuth();

        assertThat(authorizer.authorize(system, Role.SYSTEM)).isEqualTo(AccessAuthorizer.AuthResult.PASS);
        assertThat(authorizer.authorize(system, Role.USER)).isEqualTo(AccessAuthorizer.AuthResult.ACCESS_DENIED);
        assertThat(authorizer.authorize(system, Role.ADMIN)).isEqualTo(AccessAuthorizer.AuthResult.ACCESS_DENIED);
    }

    private AccessAuth auth(Role role) {
        return new AccessAuth("access-1", Set.of(role), AuthStatus.NORMAL);
    }
}
