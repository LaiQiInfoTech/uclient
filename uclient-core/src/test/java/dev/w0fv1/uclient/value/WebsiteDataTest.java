package dev.w0fv1.uclient.value;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WebsiteDataTest {
    @Test
    void callbackUrlsUseConfiguredPaths() {
        WebsiteData website = new WebsiteData();
        website.setDomain("https://example.com");
        website.setCallbackPathPrefix("/callbacks");

        assertEquals("https://example.com/callbacks/payment", website.paymentCallbackUrl());
        assertEquals("https://example.com/callbacks/user-update", website.userUpdateCallbackUrl());
    }

    @Test
    void localDomainUsesHttpAndInvalidPathIsRejected() {
        WebsiteData website = new WebsiteData();
        website.setDomain("localhost:9999");
        website.setCallbackPathPrefix("/callbacks");

        assertEquals("http://localhost:9999/callbacks/thread", website.threadCallbackUrl());
        assertEquals("http://localhost:9999/callbacks/mail", website.mailCallbackUrl());
        assertNull(website.resolveCallbackUrl("//other.example/callback"));
    }
}
