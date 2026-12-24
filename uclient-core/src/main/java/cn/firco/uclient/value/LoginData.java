package cn.firco.uclient.value;

import cn.firco.base.Result;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import cn.firco.uclient.value.eunm.AuthType;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginData {
    @Size(max = 256)
    private String account;
    @Size(max = 256)
    private String password;
    @NotNull
    private AuthType authType;

    private String code;
    @Size(max = 64)
    private String appId;
    @Size(max = 4096)
    private String token;
    private Long userId;
    @Size(max = 256)
    private String state;
    @Size(max = 256)
    private String sessionId;

    public LoginData(String username, String password, AuthType authType) {
        this.account = username;
        this.password = password;
        this.authType = authType;
    }

    public LoginData(String token, AuthType authType) {
        this.token = token;
        this.authType = authType;
    }

    public static Result<LoginData> fromBasicAuthorization(String authorization) {
        String value = authorization == null ? null : authorization.trim();
        if (value == null || value.isEmpty()) {
            return Result.fail("认证信息不能为空");
        }
        int schemeSeparator = value.indexOf(' ');
        if (schemeSeparator < 0 || !"Basic".equalsIgnoreCase(value.substring(0, schemeSeparator))) {
            return Result.fail("认证信息格式错误");
        }
        String credential;
        try {
            credential = new String(
                    Base64.getDecoder().decode(value.substring(schemeSeparator + 1).trim()),
                    StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            return Result.fail("认证信息格式错误");
        }
        int credentialSeparator = credential.indexOf(':');
        if (credentialSeparator < 0) {
            return Result.fail("认证信息格式错误");
        }
        String account = credential.substring(0, credentialSeparator).trim();
        String password = credential.substring(credentialSeparator + 1).trim();
        if (account.isEmpty()) {
            return Result.fail("账号不能为空");
        }
        if (password.isEmpty()) {
            return Result.fail("密码不能为空");
        }
        return Result.success(new LoginData(account, password, AuthType.PASSWORD));
    }
}
