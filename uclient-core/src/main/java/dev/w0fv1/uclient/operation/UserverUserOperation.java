package dev.w0fv1.uclient.operation;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.dto.user.CreateUserverUser;
import dev.w0fv1.uclient.dto.user.WebsiteUserRoleUpdate;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.LoginData;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAuthorization;
import dev.w0fv1.uclient.value.UserverLoginData;
import dev.w0fv1.uclient.value.UserverUserInfo;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;
import dev.w0fv1.uclient.value.eunm.Role;

@Slf4j
public class UserverUserOperation {
    private final UserverContext context;

    public UserverUserOperation(UserverContext context) {
        this.context = context;
    }

    public Result<UserverUserInfo> getUserInfo(AccessAuth auth) {
        UserverWebsiteCredential credential = context.websiteCredential();
        Long websiteId = credential.getId();
        String userId = auth.getAccessId();

        log.info("远程获取用户信息，userId={}, websiteId={}", userId, websiteId);

        IResponse<UserverUserInfo> response = context.userverApiClient().getUserInfo(
                websiteId,
                userId,
                context.authHeaders()
        );

        return response.requireData("获取用户信息");
    }

    public Result<List<UserverUserInfo>> listUserInfo(List<String> accessIds) {
        UserverWebsiteCredential credential = context.websiteCredential();
        IResponse<List<UserverUserInfo>> response = context.userverApiClient().listUserInfo(
                credential.getId(), accessIds, context.authHeaders());
        return response.requireData("批量获取用户信息");
    }

    public Result<List<String>> listMutedNotificationAccounts(List<String> accessIds) {
        UserverWebsiteCredential credential = context.websiteCredential();
        return context.userverApiClient().listMutedNotificationAccounts(credential.getId(), accessIds, context.authHeaders())
                .requireData("读取关闭个人通知的站点账号");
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
            log.warn("Userver 登录失败", e);
            return Result.failWithCause("登录失败：" + e.getMessage(), e);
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

    public Result<Void> updateUserRoles(String accessId, Set<Role> roles) {
        UserverWebsiteCredential credential = context.websiteCredential();
        IResponse<Void> response = context.userverApiClient().updateUserRoles(
                credential.getId(),
                accessId,
                context.authHeaders(),
                new WebsiteUserRoleUpdate(roles)
        );
        return response.toResult("设置网站用户角色");
    }
}
