package dev.w0fv1.uclient.operation;

import com.github.benmanes.caffeine.cache.Cache;
import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.dto.user.CreateUserverUser;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.LoginData;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAuthorization;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.UserverUserInfo;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class UserverUserOperation {
    private final UserverContext context;
    private final Cache<String, UserverUserInfo> userInfoCache;

    public UserverUserOperation(UserverContext context, Cache<String, UserverUserInfo> userInfoCache) {
        this.context = context;
        this.userInfoCache = userInfoCache;
    }

    public Result<UserverUserInfo> getUserInfo(AccessAuth auth) {
        UserverWebsiteCredential credential = context.websiteCredential();
        Long websiteId = credential.getId();
        String userId = auth.getAccessId();

        UserverUserInfo cachedUserInfo = userInfoCache.getIfPresent(userId);
        if (cachedUserInfo != null) {
            log.info("命中用户信息缓存，userId={}", userId);
            return Result.success(cachedUserInfo);
        }

        log.info("未命中缓存，远程获取用户信息，userId={}, websiteId={}", userId, websiteId);

        IResponse<UserverUserInfo> response = context.userverApiClient().getUserInfo(
                websiteId,
                userId,
                context.authHeaders()
        );

        Result<UserverUserInfo> result = response.requireData("获取用户信息");
        if (result.isSuccess()) {
            userInfoCache.put(userId, result.getData());
        }
        return result;
    }

    public Result<UserverAuthorization> authorize(AccessAuth auth) {
        UserverWebsiteCredential credential = context.websiteCredential();
        Long id = credential.getId();

        log.info("开始登录，userId={}, websiteId={}", auth.getAccessId(), id);

        IResponse<UserverAuthorization> response = context.userverApiClient().login(
                id,
                auth.getAccessId(),
                context.authHeaders()
        );

        return response.requireData("站点用户授权");
    }

    public Result<UserverLoginData> login(LoginData login) {
        UserverWebsiteCredential credential = context.websiteCredential();
        IResponse<UserverLoginData> response;
        try {
            response = context.userverApiClient().login(credential.getId(), context.authHeaders(), login);
        } catch (Exception e) {
            return Result.fail("登录失败：" + e.getMessage());
        }
        return response.requireData("登录");
    }

    public Result<UserverLoginData> createUser(CreateUserverUser create) {
        UserverWebsiteCredential credential = context.websiteCredential();
        if (create == null) {
            return Result.fail("用户不能为空");
        }
        IResponse<UserverLoginData> response = context.userverApiClient().createUser(
                credential.getId(),
                context.authHeaders(),
                create
        );
        return response.requireData("创建用户");
    }

    public Result<UserverUserInfo> getUserByUsername(String username) {
        UserverWebsiteCredential credential = context.websiteCredential();
        IResponse<UserverUserInfo> response = context.userverApiClient().getUserByUsername(
                credential.getId(),
                username,
                context.authHeaders()
        );
        return response.requireData("读取用户");
    }
}
