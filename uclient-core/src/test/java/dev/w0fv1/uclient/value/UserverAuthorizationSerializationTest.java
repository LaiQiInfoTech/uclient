package dev.w0fv1.uclient.value;

import dev.w0fv1.uclient.value.eunm.Gender;
import dev.w0fv1.uclient.value.eunm.Role;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class UserverAuthorizationSerializationTest {
    @Test
    void userverAuthorizationSupportsJavaSerialization() throws Exception {
        UserverUserInfo userInfo = new UserverUserInfo("access-id", "username", "avatar", "nickname", Gender.MALE, "user@example.com", "13800138000");
        UserverAccessToken accessToken = new UserverAccessToken(new Role[]{Role.USER}, "token", 3600L);
        UserverAuthorization authorization = new UserverAuthorization(userInfo, accessToken);

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        try (ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream)) {
            objectOutputStream.writeObject(authorization);
        }

        UserverAuthorization restored;
        try (ObjectInputStream objectInputStream = new ObjectInputStream(new ByteArrayInputStream(byteArrayOutputStream.toByteArray()))) {
            restored = (UserverAuthorization) objectInputStream.readObject();
        }

        assertEquals("access-id", restored.getUser().getAccessId());
        assertEquals("token", restored.getUserverAccessToken().getAccessToken());
        assertArrayEquals(new Role[]{Role.USER}, restored.getUserverAccessToken().getRoles());
    }
}
