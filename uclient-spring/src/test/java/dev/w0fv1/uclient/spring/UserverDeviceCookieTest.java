package dev.w0fv1.uclient.spring;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class UserverDeviceCookieTest {
    @Test
    void initializesOnceAndReusesCookieOnTheNextRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setSecure(true);
        request.setMethod("POST");
        MockHttpServletResponse response = new MockHttpServletResponse();
        String first = UserverAccessTokenArgumentResolver.resolveDeviceId(request, response);
        assertThat(UUID.fromString(first)).isNotNull();
        assertThat(UserverAccessTokenArgumentResolver.resolveDeviceId(request, response)).isEqualTo(first);
        assertThat(response.getHeaders("Set-Cookie")).hasSize(1);
        assertThat(response.getHeader("Set-Cookie")).contains("HttpOnly", "Secure", "SameSite=Lax", "Path=/");
        MockHttpServletRequest next = new MockHttpServletRequest();
        next.setCookies(new Cookie("userver-device", first));
        assertThat(UserverAccessTokenArgumentResolver.resolveDeviceId(next, new MockHttpServletResponse())).isEqualTo(first);
    }

    @Test
    void preservesExistingSdkFingerprintAndFallsBackForMalformedInput() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Userver-Device-Id", " browser-fingerprint ");
        request.setCookies(new Cookie("userver-device", UUID.randomUUID().toString()));
        assertThat(UserverAccessTokenArgumentResolver.resolveDeviceId(request, new MockHttpServletResponse()))
                .isEqualTo("browser-fingerprint");
        MockHttpServletRequest invalid = new MockHttpServletRequest();
        invalid.addHeader("Userver-Device-Id", "x".repeat(257));
        invalid.setCookies(new Cookie("userver-device", "invalid"));
        assertThat(UUID.fromString(UserverAccessTokenArgumentResolver.resolveDeviceId(invalid, new MockHttpServletResponse())))
                .isNotNull();
    }
}
