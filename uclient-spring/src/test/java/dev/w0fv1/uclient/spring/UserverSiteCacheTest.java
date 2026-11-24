package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.UserverConfig;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.client.UserverApiClient;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.ResponseAttachment;
import dev.w0fv1.uclient.value.UserverUserInfo;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.eunm.AuthStatus;
import dev.w0fv1.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverSiteCacheTest {
    @Test
    void isolatesPendingAttachmentsBySiteAndAccessId() {
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager();
        Userver regen = site("regen", cacheManager);
        Userver nfirco = site("nfirco", cacheManager);
        ResponseAttachment attachment = ResponseAttachment.event("regen-event");

        regen.web().addAtt("same-access-id", attachment);

        assertThat(nfirco.web().takeAtt("same-access-id")).isEmpty();
        assertThat(regen.web().takeAtt("same-access-id")).containsExactly(attachment);
        assertThat(regen.web().takeAtt("same-access-id")).isEmpty();
    }

    @Test
    void appendsAttachmentsForTheSameUser() {
        Userver site = site("regen", new ConcurrentMapCacheManager());
        ResponseAttachment first = ResponseAttachment.event("first");
        ResponseAttachment second = ResponseAttachment.event("second");

        site.web().addAtt("access-1", first);
        site.web().addAtt("access-1", second);

        assertThat(site.web().takeAtt("access-1")).containsExactly(first, second);
    }

    @Test
    void cachesUserInfoInsideTheOwningSiteCache() {
        UserverApiClient client = mock(UserverApiClient.class);
        UserverUserInfo userInfo = new UserverUserInfo();
        userInfo.setAccessId("access-1");
        when(client.getUserInfo(anyLong(), anyString(), anyMap()))
                .thenReturn(IResponse.success(userInfo));
        ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager();
        UserverConfig config = config("regen");
        Userver site = new dev.w0fv1.uclient.spring.SpringWebsiteBuilder("regen", config, cacheManager)
                .apiClient(client)
                .build();
        AccessAuth auth = new AccessAuth(
                "access-1",
                Set.of(Role.USER),
                AuthStatus.NORMAL);

        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);
        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);
        site.web().invalidateUserInfo("access-1");
        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);

        verify(client, times(2)).getUserInfo(anyLong(), anyString(), anyMap());
    }

    private Userver site(String name, ConcurrentMapCacheManager cacheManager) {
        return new dev.w0fv1.uclient.spring.SpringWebsiteBuilder(name, config(name), cacheManager).build();
    }

    private UserverConfig config(String name) {
        return UserverConfig.builder()
                .baseUrl("accounts.example.com")
                .websiteCredential(new UserverWebsiteCredential(
                        1L,
                        name + "-uuid",
                        name + "-secret"))
                .userTokenSecret(name + "-token-secret")
                .build();
    }
}
