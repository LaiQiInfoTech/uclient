package dev.w0fv1.uclient.authorizer;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.auth0.jwt.interfaces.Claim;
import com.auth0.jwt.interfaces.DecodedJWT;
import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;
import java.util.Date;

public class AccessTokenUtils {

    public AccessAuth decodeAuthorizationHeader(String authorization, String secret) {
        String token = authorization.trim();
        if (token.regionMatches(true, 0, "Bearer ", 0, "Bearer ".length())) {
            token = token.substring("Bearer ".length()).trim();
        }
        return decodeAccessToken(token, secret);
    }

    public AccessAuth decodeAccessToken(String token, String secret) {
        AccessAuth auth = new AccessAuth();
        try {
            Algorithm algorithm = Algorithm.HMAC256(secret);
            JWTVerifier verifier = JWT.require(algorithm).build();
            DecodedJWT jwt = verifier.verify(token);

            Claim accessId = jwt.getClaim("accessId");
            Claim roles = jwt.getClaim("roles");

            Date expiresTime = jwt.getExpiresAt();

            auth.setAccessId(accessId.asString());
            auth.setRoleNames(roles.asArray(String.class));


        } catch (TokenExpiredException exception) {
            DecodedJWT jwt = JWT.decode(token);
            Claim accessId = jwt.getClaim("accessId");
            Claim roles = jwt.getClaim("roles");
            auth.setAccessId(accessId.asString());
            auth.setRoleNames(roles.asArray(String.class));

            auth.setStatus(AuthStatus.EXPIRED);
        } catch (JWTVerificationException exception) {
            auth.setRoles(new Role[]{Role.ANONYMOUS});
            auth.setStatus(AuthStatus.INVALID);
        } catch (Exception exception) {
            auth.setRoles(new Role[]{Role.ANONYMOUS});
            auth.setStatus(AuthStatus.INVALID);

        }
        return auth;
    }
}



