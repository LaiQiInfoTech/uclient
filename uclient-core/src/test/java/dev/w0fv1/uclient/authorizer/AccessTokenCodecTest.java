package dev.w0fv1.uclient.authorizer;

import dev.w0fv1.uclient.value.UserverAccessToken;
import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

class AccessTokenCodecTest {
    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private static final String SECRET = "access-token-secret";
    private static final String AUDIENCE = "userver:website:site-1";
    private final AccessTokenCodec tokenUtils =
            new AccessTokenCodec(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void issuedTokenRoundTripsIdentityRolesAndExpiration() {
        AccessAuth auth = new AccessAuth();
        auth.setAccessId("user-1");
        auth.setRoles(new Role[]{Role.USER});

        UserverAccessToken token = tokenUtils.issueAccessToken(
                auth,
                AUDIENCE,
                SECRET,
                Duration.ofHours(48));
        AccessAuth decoded = tokenUtils.decodeAccessToken(token.getAccessToken(), AUDIENCE, SECRET);

        assertThat(decoded.getAccessId()).isEqualTo("user-1");
        assertThat(decoded.getRoles()).containsExactly(Role.USER);
        assertThat(decoded.getStatus()).isEqualTo(AuthStatus.NORMAL);
        assertThat(decoded.getExpiresAt().toInstant()).isEqualTo(NOW.plus(Duration.ofHours(48)));
        assertThat(token.getExpiration()).isEqualTo(NOW.plus(Duration.ofHours(48)).toEpochMilli());
    }

    @Test
    void expiredTokenCannotBeRenewedAsAValidIdentity() {
        AccessAuth auth = new AccessAuth();
        auth.setAccessId("user-1");
        auth.setRoles(new Role[]{Role.USER});

        AccessTokenCodec pastIssuer = new AccessTokenCodec(
                Clock.fixed(NOW.minus(Duration.ofHours(49)), ZoneOffset.UTC));
        UserverAccessToken token = pastIssuer.issueAccessToken(
                auth,
                AUDIENCE,
                SECRET,
                Duration.ofHours(48));

        AccessAuth decoded = tokenUtils.decodeAccessToken(token.getAccessToken(), AUDIENCE, SECRET);

        assertThat(decoded.getStatus()).isEqualTo(AuthStatus.EXPIRED);
    }

    @Test
    void tokenCannotBeUsedByAnotherWebsite() {
        AccessAuth auth = new AccessAuth();
        auth.setAccessId("user-1");
        auth.setRoles(new Role[]{Role.USER});

        UserverAccessToken token = tokenUtils.issueAccessToken(
                auth,
                AUDIENCE,
                SECRET,
                Duration.ofHours(48));

        AccessAuth decoded = tokenUtils.decodeAccessToken(
                token.getAccessToken(),
                "userver:website:site-2",
                SECRET);

        assertThat(decoded.getStatus()).isEqualTo(AuthStatus.INVALID);
    }
}
