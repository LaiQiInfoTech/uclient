package cn.firco.uclient.spring;

import cn.firco.uclient.Userver;

import cn.firco.uclient.UserverConfig;
import cn.firco.uclient.authorizer.AccessAuth;
import cn.firco.uclient.client.UserverApiClient;
import cn.firco.uclient.value.IResponse;
import cn.firco.uclient.value.ResponseAttachment;
import cn.firco.uclient.value.UserverUserInfo;
import cn.firco.uclient.value.UserverWebsiteCredential;
import cn.firco.uclient.value.eunm.AuthStatus;
import cn.firco.uclient.value.eunm.Role;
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
        Userver siteB = site("site-b", cacheManager);
        Userver siteA = site("site-a", cacheManager);
        ResponseAttachment attachment = ResponseAttachment.event("site-b-event");

        siteB.web().addAtt("same-access-id", attachment);

        assertThat(siteA.web().takeAtt("same-access-id")).isEmpty();
        assertThat(siteB.web().takeAtt("same-access-id")).containsExactly(attachment);
        assertThat(siteB.web().takeAtt("same-access-id")).isEmpty();
    }

    @Test
    void appendsAttachmentsForTheSameUser() {
        Userver site = site("site-b", new ConcurrentMapCacheManager());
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
        UserverConfig config = config("site-b");
        Userver site = new cn.firco.uclient.spring.SpringWebsiteBuilder("site-b", config, cacheManager)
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
        return new cn.firco.uclient.spring.SpringWebsiteBuilder(name, config(name), cacheManager).build();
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
