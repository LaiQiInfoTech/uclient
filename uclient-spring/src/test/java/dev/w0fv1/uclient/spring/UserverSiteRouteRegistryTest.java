package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.dto.TrackBehavior;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.AiGeneration;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.UserverUserUpdate;
import dev.w0fv1.uclient.value.UserverWalletTransferRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserverSiteRouteRegistryTest {
    @Test
    void aiCompletionIsDeliveredToTheAuthenticatedSiteSubscriber() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        Userver beta = site("beta", 12L, "beta-uuid", "beta-secret");
        AtomicReference<AiGeneration> completed = new AtomicReference<>();
        AtomicReference<AiGeneration> other = new AtomicReference<>();
        String body = """
                {"id":"image-1","model":"flux","type":"IMAGE","status":"SUCCEEDED","output":{"url":"image.png"},"usage":{"credits":3}}
                """;
        try (AutoCloseable subscription = alpha.ai().image().listen(completed::set);
             AutoCloseable otherSubscription = beta.ai().image().listen(other::set);
             AutoCloseable unrelated = alpha.ai().speech().listen(other::set)) {
            MockMvc mvc = mvc(List.of(alpha, beta), List.of());
            mvc.perform(post("/api/alpha/userver/callback/ai-generation-completed")
                            .header("Website-Uuid", "alpha-uuid")
                            .header("Website-Secret", "alpha-secret")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk());
            assertThat(completed.get().id()).isEqualTo("image-1");
            assertThat(completed.get().usage().credits()).isEqualByComparingTo("3");
            assertThat(other.get()).isNull();
        }
        assertThat(alpha.ai().deliver(completed.get()).isFailed()).isTrue();
    }
    @Test
    void rejectsDuplicatePushIdentityWithDifferentRoutePrefixes() {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        Userver beta = site("beta", 11L, "alpha-uuid", "alpha-secret");
        List<Userver> sites = List.of(alpha, beta);
        try (SiteDelivery delivery = new SiteDelivery(sites, UserverSiteRouteRegistry.callbacksBySite(sites, List.of()))) {
            assertThatThrownBy(delivery::start).isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Duplicate userver site identity");
        }
    }

    @Test
    void failedRegistrationIsRetriedWithoutStoppingTheApplication() throws Exception {
        CountDownLatch retried = new CountDownLatch(2);
        UserverConfig config = UserverConfig.builder().protocol("http").baseUrl("localhost:1")
                .credentialsSupplier(() -> {
                    retried.countDown();
                    throw new IllegalStateException("unavailable");
                }).build();
        Userver site = new SpringWebsiteBuilder("local", config, new ConcurrentMapCacheManager())
                .apiPrefix("/site").callbackPathPrefix("/callback").build();
        List<Userver> sites = List.of(site);
        try (SiteDelivery delivery = new SiteDelivery(sites, UserverSiteRouteRegistry.callbacksBySite(sites, List.of()))) {
            delivery.start();
            assertThat(retried.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void buildingCallbackRoutesDoesNotContactAnUnstartedLocalServer() {
        UserverConfig config = UserverConfig.builder().protocol("http").baseUrl("localhost:1")
                .credentialsSupplier(() -> { throw new AssertionError("registration before readiness"); }).build();
        Userver site = new SpringWebsiteBuilder("local", config, new ConcurrentMapCacheManager())
                .apiPrefix("/site").callbackPathPrefix("/callback").build();
        UserverSiteRouteRegistry.create(List.of(site), List.of());
    }

    @Test
    void customEventsUseTheSameListenerForPathCallbacksAndWebSocketFrames() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        List<String> received = new java.util.ArrayList<>();
        UserverCallbackContributor contributor = UserverCallbackContributor.forSite(
                "alpha", callbacks -> callbacks.event("review", Review.class, payload -> {
                    received.add(payload.reference());
                    return Result.success();
                }));
        MockMvc mvc = mvc(List.of(alpha), List.of(contributor));
        mvc.perform(post("/api/alpha/userver/callback/review")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reference\":\"http\"}"))
                .andExpect(status().isOk());
        UserverSiteCallbackRegistry registry = UserverSiteRouteRegistry.callbacksBySite(List.of(alpha), List.of(contributor)).get("alpha");
        UserverSiteRouteRegistry.DeliveryResult result = UserverSiteRouteRegistry.dispatch(alpha, registry, "review",
                tools.jackson.databind.json.JsonMapper.shared().readTree("{\"reference\":\"socket\"}"));
        assertThat(result.status()).isEqualTo(org.springframework.http.HttpStatus.OK);
        assertThat(received).containsExactly("http", "socket");
    }

    record Review(String reference) {}

    @Test
    void registersNoRoutesWhenThereAreNoWebClients() throws Exception {
        MockMvcBuilders.routerFunctions(UserverSiteRouteRegistry.create(List.of(), List.of())).build()
                .perform(get("/api/alpha/userver/auth-bootstrap"))
                .andExpect(status().isNotFound());
    }

    @Test
    void refundCallbackAuthenticatesSiteAndPreservesProcessingStatus() throws Exception {
        Userver site = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        AtomicReference<dev.w0fv1.uclient.value.UserverRefund> received = new AtomicReference<>();
        UserverCallbackContributor contributor = UserverCallbackContributor.forSite("alpha", callbacks -> callbacks.refund(refund -> {
            received.set(refund);
            return Result.success();
        }));
        MockMvc mvc = mvc(List.of(site), List.of(contributor));
        String body = "{\"uuid\":\"refund\",\"paymentUuid\":\"payment\",\"requestId\":\"request\",\"amount\":10.00,\"status\":\"PROCESSING\",\"revision\":0}";
        mvc.perform(post("/api/alpha/userver/callback/refund").header("Website-Uuid", "alpha-uuid")
                .header("Website-Secret", "wrong").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        assertThat(received.get()).isNull();
        mvc.perform(post("/api/alpha/userver/callback/refund").header("Website-Uuid", "alpha-uuid")
                .header("Website-Secret", "alpha-secret").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(content().string("success"));
        assertThat(received.get().status()).isEqualTo(dev.w0fv1.uclient.value.eunm.RefundStatus.PROCESSING);
        mvc.perform(post("/api/alpha/userver/callback/refund").header("Website-Uuid", "alpha-uuid")
                .header("Website-Secret", "alpha-secret").contentType(MediaType.APPLICATION_JSON).content(body.replace("10.00", "0")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bindsOnlyTheSignedRecipientAndRejectsAnotherSite() throws Exception {
        UserverApiClient client = mock(UserverApiClient.class);
        Userver site = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder("alpha", config(11L, "alpha-uuid", "alpha-secret"), new ConcurrentMapCacheManager())
                .apiPrefix("/api/alpha/userver").apiClient(client).build();
        dev.w0fv1.uclient.dto.RegisterNotificationDevice device = new dev.w0fv1.uclient.dto.RegisterNotificationDevice("android", "i", "t", true, java.util.Set.of("frontend"));
        when(client.bindNotificationDevice(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.anyMap(),
                org.mockito.ArgumentMatchers.eq("alice"), org.mockito.ArgumentMatchers.eq(device))).thenReturn(IResponse.success());
        dev.w0fv1.uclient.authorizer.AccessAuth auth = new dev.w0fv1.uclient.authorizer.AccessAuth("alice", java.util.Set.of(dev.w0fv1.uclient.value.eunm.Role.USER),
                dev.w0fv1.uclient.value.eunm.AuthStatus.NORMAL);
        dev.w0fv1.uclient.authorizer.AccessTokenCodec tokens = new dev.w0fv1.uclient.authorizer.AccessTokenCodec();
        String audience = dev.w0fv1.uclient.value.UserverTokenAudience.website("alpha-uuid");
        String token = tokens.issueAccessToken(auth, audience, "token-alpha-secret", java.time.Duration.ofHours(1)).getAccessToken();
        MockMvc mvc = mvc(List.of(site), List.of());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/alpha/userver/notification/device?accessId=bob")
                .header("Access-Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"application\":\"android\",\"installation\":\"i\",\"token\":\"t\",\"enabled\":true,\"channels\":[\"frontend\"]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.isf").value(false));
        verify(client).bindNotificationDevice(org.mockito.ArgumentMatchers.eq(11L), org.mockito.ArgumentMatchers.anyMap(),
                org.mockito.ArgumentMatchers.eq("alice"), org.mockito.ArgumentMatchers.eq(device));
        String wrongSite = tokens.issueAccessToken(auth, dev.w0fv1.uclient.value.UserverTokenAudience.website("beta-uuid"),
                "token-alpha-secret", java.time.Duration.ofHours(1)).getAccessToken();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/alpha/userver/notification/device")
                .header("Access-Authorization", wrongSite).param("application", "android").param("installation", "i"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void notificationDeviceRequiresAuthenticatedSiteUser() throws Exception {
        MockMvc mvc = mvc(List.of(site("alpha", 11L, "alpha-uuid", "alpha-secret")), List.of());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/alpha/userver/notification/device")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"application\":\"android\",\"installation\":\"i\",\"token\":\"t\",\"enabled\":true,\"channels\":[\"frontend\"]}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void buildsSiteScopedAccountCenterLinkWithReturnUrl() {
        Userver site = site("alpha", 11L, "alpha-uuid", "alpha-secret");

        UriComponents account = UriComponentsBuilder.fromUriString(site.web().buildAccountLink(
                "https://fallback.example.com",
                "https://app.example.com/manage/nfirco/order?status=paid")).build();

        assertThat(account.toString()).startsWith("https://accounts.example.com/login?");
        assertThat(account.getQueryParams().getFirst("id")).isEqualTo("11");
        assertThat(UriUtils.decode(
                        account.getQueryParams().getFirst("redirect"),
                        StandardCharsets.UTF_8))
                .isEqualTo("https://app.example.com/manage/nfirco/order?status=paid");
        assertThat(account.getQueryParams().getFirst("view")).isEqualTo("home");
    }

    @Test
    void accountCenterLinkUsesFallbackOriginWhenPublicOriginIsNotConfigured() {
        Userver site = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(
                        "alpha",
                        config(11L, "alpha-uuid", "alpha-secret"),
                        new ConcurrentMapCacheManager())
                .build();

        URI account = URI.create(site.web().buildAccountLink(
                "http://127.0.0.1:9999",
                "http://127.0.0.1:9999/manage/nfirco"));

        assertThat(account.getScheme()).isEqualTo("http");
        assertThat(account.getHost()).isEqualTo("127.0.0.1");
        assertThat(account.getPort()).isEqualTo(9999);
    }

    @Test
    void publicLinksUseTheConfiguredLoginPath() {
        UserverConfig config = UserverConfig.builder()
                .websiteCredential(new UserverWebsiteCredential(11L, "alpha-uuid", "alpha-secret"))
                .userTokenSecret("token-alpha")
                .protocol("https")
                .baseUrl("accounts.example.com")
                .loginPath("/identity/login")
                .build();
        Userver site = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder("alpha", config, new ConcurrentMapCacheManager())
                .publicUserverOrigin("https://accounts.example.com")
                .build();

        URI login = URI.create(site.web().buildLoginLink(
                "https://fallback.example.com",
                "https://app.example.com/manage/nfirco"));

        assertThat(login.getPath()).isEqualTo("/identity/login");
    }

    @Test
    void exposesAuthenticationBootstrapForTheConfiguredSite() throws Exception {
        MockMvc mvc = mvc(List.of(site("alpha", 11L, "alpha-uuid", "alpha-secret")), List.of());

        mvc.perform(get("/api/alpha/userver/auth-bootstrap"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("1"))
                .andExpect(jsonPath("$.data.websiteId").value(11))
                .andExpect(jsonPath("$.data.userverOrigin").value("https://accounts.example.com"))
                .andExpect(jsonPath("$.data.trackPath").value("/api/alpha/userver/track"));
    }

    @Test
    void proxiesTrackingThroughTheSameOriginWithoutBrowserCredentials() throws Exception {
        UserverApiClient apiClient = mock(UserverApiClient.class);
        Userver site = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(
                        "alpha",
                        config(11L, "alpha-uuid", "alpha-secret"),
                        new ConcurrentMapCacheManager())
                .apiClient(apiClient)
                .build();
        TrackBehavior event = new TrackBehavior("button.signup.click");
        when(apiClient.track(
                11L,
                java.util.Map.of("Authorization", "Bearer alpha-secret"),
                event)).thenReturn(IResponse.success());
        MockMvc mvc = mvc(List.of(site), List.of());

        mvc.perform(post("/api/alpha/userver/track")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"key\":\"button.signup.click\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("1"));

        verify(apiClient).track(
                11L,
                java.util.Map.of("Authorization", "Bearer alpha-secret"),
                event);
    }

    @Test
    void callbackRouteRejectsCredentialsFromAnotherSite() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        Userver beta = site("beta", 22L, "beta-uuid", "beta-secret");
        MockMvc mvc = mvc(List.of(alpha, beta), List.of());

        mvc.perform(post("/api/alpha/userver/callback/user-update")
                        .header("Website-Uuid", "beta-uuid")
                        .header("Website-Secret", "beta-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user\":{\"accessId\":\"user-1\"},\"roles\":[\"ADMIN\"],\"userStatus\":\"NORMAL\",\"websiteUserStatus\":\"NORMAL\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("fail: unauthorized"));

        mvc.perform(post("/api/alpha/userver/callback/user-update")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user\":{\"accessId\":\"user-1\"},\"roles\":[\"ADMIN\"],\"userStatus\":\"NORMAL\",\"websiteUserStatus\":\"NORMAL\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("success"));
    }

    @Test
    void callbackMustBeExplicitlySupportedByTheSite() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        MockMvc mvc = mvc(List.of(alpha), List.of());

        mvc.perform(post("/api/alpha/userver/callback/payment")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"order-1\"}"))
                .andExpect(status().isNotImplemented())
                .andExpect(content().string("fail: payment callback is unsupported for alpha"));
    }

    @Test
    void contributorAttachesBusinessCallbackToOneNamedSite() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        AtomicReference<String> handledOrder = new AtomicReference<>();
        UserverCallbackContributor contributor = UserverCallbackContributor.forSite(
                "alpha",
                callbacks -> callbacks.payment(notify -> {
                    handledOrder.set(notify.getOrderId());
                    return Result.success();
                }));
        MockMvc mvc = mvc(List.of(alpha), List.of(contributor));

        mvc.perform(post("/api/alpha/userver/callback/payment")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"orderId\":\"order-1\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("success"));

        org.assertj.core.api.Assertions.assertThat(handledOrder).hasValue("order-1");
    }

    @Test
    void userUpdateCallbackReceivesSiteRolesAndStatuses() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        AtomicReference<UserverUserUpdate> handled = new AtomicReference<>();
        UserverCallbackContributor contributor = UserverCallbackContributor.forSite(
                "alpha",
                callbacks -> callbacks.userUpdate(update -> {
                    handled.set(update);
                    return Result.success();
                }));
        MockMvc mvc = mvc(List.of(alpha), List.of(contributor));

        mvc.perform(post("/api/alpha/userver/callback/user-update")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"user\":{\"accessId\":\"user-1\"},\"roles\":[\"USER\",\"ADMIN\"],\"userStatus\":\"NORMAL\",\"websiteUserStatus\":\"PREVIEW\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("success"));

        assertThat(handled.get().roles()).containsExactlyInAnyOrder(
                dev.w0fv1.uclient.value.eunm.Role.USER,
                dev.w0fv1.uclient.value.eunm.Role.ADMIN);
        assertThat(handled.get().websiteUserStatus())
                .isEqualTo(dev.w0fv1.uclient.value.eunm.Status.PREVIEW);
    }

    @Test
    void walletTransferCallbackIsSiteScoped() throws Exception {
        Userver alpha = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        AtomicReference<UserverWalletTransferRequest> handled = new AtomicReference<>();
        UserverCallbackContributor contributor = UserverCallbackContributor.forSite(
                "alpha", callbacks -> callbacks.walletTransfer(notify -> {
                    handled.set(notify);
                    return Result.success();
                }));
        MockMvc mvc = mvc(List.of(alpha), List.of(contributor));

        mvc.perform(post("/api/alpha/userver/callback/wallet-transfer")
                        .header("Website-Uuid", "alpha-uuid")
                        .header("Website-Secret", "alpha-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"uuid\":\"transfer-1\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("success"));

        assertThat(handled.get().getUuid()).isEqualTo("transfer-1");
    }

    @Test
    void duplicateRouteOwnershipFailsDuringApplicationStartup() {
        Userver first = site("alpha", 11L, "alpha-uuid", "alpha-secret");
        Userver duplicate = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(
                        "other",
                        config(22L, "other-uuid", "other-secret"),
                        new ConcurrentMapCacheManager())
                .apiPrefix("/api/alpha/userver")
                .callbackPathPrefix("/api/other/userver/callback")
                .publicUserverOrigin("https://accounts.example.com")
                .build();

        assertThatThrownBy(() -> UserverSiteRouteRegistry.create(List.of(first, duplicate), List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate userver site apiPrefix");
    }

    private MockMvc mvc(List<Userver> sites, List<UserverCallbackContributor> contributors) {
        return MockMvcBuilders.routerFunctions(UserverSiteRouteRegistry.create(sites, contributors)).build();
    }

    private Userver site(String name, Long id, String uuid, String secret) {
        return new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(
                        name,
                        config(id, uuid, secret),
                        new ConcurrentMapCacheManager())
                .apiPrefix("/api/" + name + "/userver")
                .callbackPathPrefix("/api/" + name + "/userver/callback")
                .publicUserverOrigin("https://accounts.example.com")
                .build();
    }

    private UserverConfig config(Long id, String uuid, String secret) {
        return UserverConfig.builder()
                .websiteCredential(new UserverWebsiteCredential(id, uuid, secret))
                .userTokenSecret("token-" + secret)
                .protocol("https")
                .baseUrl("accounts.example.com")
                .build();
    }
}
