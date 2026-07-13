package dev.w0fv1.uclient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverConnectionTest {
    @Test
    void roundTripsVersionedConnection() {
        UserverConnection connection = UserverConnection.of(103L, "site-uuid", "site-secret", "token-secret");

        UserverConnection parsed = UserverConnection.parse(connection.toJson());

        assertThat(parsed).isEqualTo(connection);
        assertThat(parsed.websiteCredential().getId()).isEqualTo(103L);
    }

    @Test
    void rejectsIncompleteConnection() {
        assertThatThrownBy(() -> UserverConnection.parse("""
                {"version":1,"websiteId":103,"websiteUuid":"site-uuid"}
                """))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsUnknownVersion() {
        assertThatThrownBy(() -> UserverConnection.parse("""
                {"version":2,"websiteId":103,"websiteUuid":"uuid","websiteSecret":"secret","userTokenSecret":"token"}
                """))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("version");
    }
}
