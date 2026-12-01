package dev.w0fv1.uclient.authorizer;

import org.slf4j.LoggerFactory;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;
import dev.w0fv1.uclient.value.UserverAccessToken;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Objects;

public class AccessTokenCodec {
    private final Clock clock;

    public AccessTokenCodec() {
        this(Clock.systemUTC());
    }

    public AccessTokenCodec(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    public UserverAccessToken issueAccessToken(
            AccessAuth auth,
            String audience,
            String secret,
            Duration validity) {
        Objects.requireNonNull(auth, "auth is required");
        if (audience == null || audience.isBlank()) {
            throw new IllegalArgumentException("audience is required");
        }
        Objects.requireNonNull(validity, "validity is required");
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("secret is required");
        }
        if (validity.isZero() || validity.isNegative()) {
            throw new IllegalArgumentException("validity must be positive");
        }

        Instant issuedAt = clock.instant();
        Instant expiresAt = issuedAt.plus(validity);
        String token = JWT.create()
                .withIssuedAt(issuedAt)
                .withExpiresAt(expiresAt)
                .withAudience(audience)
                .withClaim("accessId", auth.getAccessId())
                .withArrayClaim("roles", auth.getRolesStr())
                .sign(Algorithm.HMAC256(secret));
        Role[] roles = auth.getRoles().toArray(Role[]::new);
        return new UserverAccessToken(roles, token, expiresAt.toEpochMilli());
    }

    public AccessAuth decodeAuthorizationHeader(String authorization, String audience, String secret) {
        String token = authorization.trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
            token = token.substring("Bearer ".length()).trim();
        }
        return decodeAccessToken(token, audience, secret);
    }

    public AccessAuth decodeAccessToken(String token, String audience, String secret) {
        AccessAuth auth = new AccessAuth();
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            JWTVerifier verifier = JWT.require(algorithm).withAudience(audience).build();
            DecodedJWT jwt = verifier.verify(token);

            Claim accessId = jwt.getClaim("accessId");
            Claim roles = jwt.getClaim("roles");

            Date expiresTime = jwt.getExpiresAt();

            auth.setAccessId(accessId.asString());
            auth.setRoleNames(roles.asArray(String.class));
            if (expiresTime != null) {
                auth.setExpiresAt(expiresTime.toInstant().atOffset(ZoneOffset.UTC));
            }


        } catch (TokenExpiredException exception) {
            DecodedJWT jwt = JWT.decode(token);
            Claim accessId = jwt.getClaim("accessId");
            Claim roles = jwt.getClaim("roles");
            auth.setAccessId(accessId.asString());
            auth.setRoleNames(roles.asArray(String.class));
            Date expiresTime = jwt.getExpiresAt();
            if (expiresTime != null) {
                auth.setExpiresAt(expiresTime.toInstant().atOffset(ZoneOffset.UTC));
            }

            auth.setStatus(AuthStatus.EXPIRED);
        } catch (JWTVerificationException exception) {
            auth.setRoles(new Role[]{Role.ANONYMOUS});
            auth.setStatus(AuthStatus.INVALID);
        } catch (Exception exception) {
            LoggerFactory.getLogger(AccessTokenCodec.class).warn("解析访问身份失败", exception);
            auth.setRoles(new Role[]{Role.ANONYMOUS});
            auth.setStatus(AuthStatus.INVALID);

        }
        return auth;
    }
}



