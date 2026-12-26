package cn.firco.uclient.spring;

import cn.firco.base.Result;
import cn.firco.uclient.Userver;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import cn.firco.uclient.UserverConfig;
import cn.firco.uclient.authorizer.AccessAuth;
import cn.firco.uclient.value.IResponse;
import cn.firco.uclient.value.UserverAccessToken;
import cn.firco.uclient.value.UserverAuthorization;
import cn.firco.uclient.value.UserverTokenAudience;
import cn.firco.uclient.value.UserverWebsiteCredential;
import cn.firco.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserverResponseAttachmentAdviceTest {
    private static final String SECRET = "site-b-secret";
    private final Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final Userver site = site();
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new Fixture())
            .setCustomArgumentResolvers(new UserverSiteAccessTokenArgumentResolver(List.of(site)))
            .setControllerAdvice(new UserverResponseAttachmentAdvice(
                    Clock.fixed(now, ZoneOffset.UTC)))
            .build();

    @Test
    void attachesRenewedTokenWhenValidTokenIsNearExpiration() throws Exception {
        mvc.perform(get("/fixture")
                        .header("Access-Authorization", token(now.plus(Duration.ofMinutes(30))))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("user-1"))
                .andExpect(jsonPath("$.att[0].type").value("ACCESS_TOKEN"))
                .andExpect(jsonPath("$.att[0].value").value("renewed-token"));
    }

    @Test
    void doesNotAttachTokenOutsideRenewalWindow() throws Exception {
        mvc.perform(get("/fixture")
                        .header("Access-Authorization", token(now.plus(Duration.ofHours(3))))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.att").isEmpty());
    }

    @Test
    void doesNotAttachTokenForAnonymousRequest() throws Exception {
        mvc.perform(get("/anonymous").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.att").isEmpty());
    }

    @Test
    void renewedTokenComesFromUserverAuthorization() throws Exception {
        mvc.perform(get("/fixture")
                        .header("Access-Authorization", token(now.plus(Duration.ofMinutes(30))))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.att[0].value").value("renewed-token"));
    }

    @Test
    void returnsPendingAttachmentOnceOnTheUsersNextResponse() throws Exception {
        site.web().addAtt(
                "user-1",
                cn.firco.uclient.value.ResponseAttachment.event("membership-updated"));

        mvc.perform(get("/fixture")
                        .header("Access-Authorization", token(now.plus(Duration.ofHours(3))))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.att[0].type").value("EVENT"))
                .andExpect(jsonPath("$.att[0].value").value("membership-updated"));

        mvc.perform(get("/fixture")
                        .header("Access-Authorization", token(now.plus(Duration.ofHours(3))))
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.att").isEmpty());
    }

    private Userver site() {
        UserverConfig config = UserverConfig.builder()
                .baseUrl("accounts.example.com")
                .websiteCredential(new UserverWebsiteCredential(1L, "site-b-uuid", "site-b-secret"))
                .userTokenSecret(SECRET)
                .accessTokenValidity(Duration.ofHours(48))
                .accessTokenRenewalWindow(Duration.ofHours(2))
                .build();
        Userver site = spy(new cn.firco.uclient.spring.SpringWebsiteBuilder("site-b", config, new ConcurrentMapCacheManager()).build());
        doReturn(Result.success(new UserverAuthorization(
                null,
                new UserverAccessToken(new Role[]{Role.USER}, "renewed-token", 1L)
        ))).when(site).authorize(any(AccessAuth.class));
        return site;
    }

    private String token(Instant expiresAt) {
        return JWT.create()
                .withAudience(UserverTokenAudience.website("site-b-uuid"))
                .withExpiresAt(Date.from(expiresAt))
                .withClaim("accessId", "user-1")
                .withArrayClaim("roles", new String[]{Role.USER.name()})
                .sign(Algorithm.HMAC256(SECRET));
    }

    @RestController
    private static final class Fixture {
        @GetMapping("/fixture")
        IResponse<String> fixture(
                @UserverWebsiteUserAccessControl(site = "site-b", role = Role.USER) AccessAuth auth) {
            return IResponse.success(auth.getAccessId());
        }

        @GetMapping("/anonymous")
        IResponse<String> anonymous(
                @UserverWebsiteUserAccessControl(site = "site-b", role = Role.ANONYMOUS) AccessAuth auth) {
            return IResponse.success(auth.getAccessId());
        }
    }
}
