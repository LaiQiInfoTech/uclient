package cn.firco.uclient.value;

import cn.firco.base.Result;

import cn.firco.uclient.value.eunm.AuthType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class LoginDataTest {
    @Test
    void parsesUtf8BasicAuthorization() {
        String credential = Base64.getEncoder().encodeToString(
                "用户+Book:pass+密码:tail".getBytes(StandardCharsets.UTF_8));

        Result<LoginData> result = LoginData.fromBasicAuthorization("Basic " + credential);

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData().getAccount()).isEqualTo("用户+Book");
        assertThat(result.getData().getPassword()).isEqualTo("pass+密码:tail");
        assertThat(result.getData().getAuthType()).isEqualTo(AuthType.PASSWORD);
    }

    @Test
    void rejectsNonBasicAuthorization() {
        Result<LoginData> result = LoginData.fromBasicAuthorization("Bearer token");

        assertThat(result.isFailed()).isTrue();
    }
}
