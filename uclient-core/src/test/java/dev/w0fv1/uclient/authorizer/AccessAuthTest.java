package dev.w0fv1.uclient.authorizer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessAuthTest {
    @Test
    void normalizesOptionalDeviceIdAtTheRequestBoundary() {
        AccessAuth auth = AccessAuth.AnonymousAccessAuth();

        auth.setDeviceId(" device-1 ");
        assertThat(auth.getDeviceId()).isEqualTo("device-1");

        auth.setDeviceId("x".repeat(257));
        assertThat(auth.getDeviceId()).isNull();
    }
}
