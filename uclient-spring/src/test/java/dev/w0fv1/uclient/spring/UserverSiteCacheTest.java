package dev.w0fv1.uclient.spring;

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
        UserverSite regen = site("regen", cacheManager);
        UserverSite nfirco = site("nfirco", cacheManager);
        ResponseAttachment attachment = ResponseAttachment.event("regen-event");

        regen.addAtt("same-access-id", attachment);

        assertThat(nfirco.takeAtt("same-access-id")).isEmpty();
        assertThat(regen.takeAtt("same-access-id")).containsExactly(attachment);
        assertThat(regen.takeAtt("same-access-id")).isEmpty();
    }

    @Test
    void appendsAttachmentsForTheSameUser() {
        UserverSite site = site("regen", new ConcurrentMapCacheManager());
        ResponseAttachment first = ResponseAttachment.event("first");
        ResponseAttachment second = ResponseAttachment.event("second");

        site.addAtt("access-1", first);
        site.addAtt("access-1", second);

        assertThat(site.takeAtt("access-1")).containsExactly(first, second);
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
        UserverSite site = UserverSite.builder("regen", config, cacheManager)
                .apiClient(client)
                .build();
        AccessAuth auth = new AccessAuth(
                "access-1",
                Set.of(Role.USER),
                AuthStatus.NORMAL);

        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);
        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);
        site.invalidateUserInfo("access-1");
        assertThat(site.getUserInfo(auth).getData()).isSameAs(userInfo);

        verify(client, times(2)).getUserInfo(anyLong(), anyString(), anyMap());
    }

    private UserverSite site(String name, ConcurrentMapCacheManager cacheManager) {
        return UserverSite.builder(name, config(name), cacheManager).build();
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
