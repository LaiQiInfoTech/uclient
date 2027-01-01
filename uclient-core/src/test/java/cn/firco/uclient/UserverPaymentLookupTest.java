package cn.firco.uclient;

import cn.firco.base.Result;
import cn.firco.uclient.value.UserverWebsiteCredential;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class UserverPaymentLookupTest {
    @Test
    void looksUpThePaymentBySiteAndBusinessOrderAndPreservesBusinessFailures() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setBody("""
                    {"code":"1","isf":false,"data":"payment-uuid"}
                    """));
            server.enqueue(new MockResponse().setBody("""
                    {"code":"PAYMENT_AMBIGUOUS","isf":true,"msg":"订单关联多笔支付单"}
                    """));
            Userver client = new Userver(UserverConfig.builder()
                    .baseUrl("example.test")
                    .apiwUrl(server.url("/apiw").toString())
                    .websiteCredential(new UserverWebsiteCredential(7L, "test-site", "test-key"))
                    .build());
            String orderId = "order +#?/&";

            Result<String> result = client.findPaymentUuidByOrderId(orderId);

            assertThat(result.getData()).isEqualTo("payment-uuid");
            RecordedRequest lookup = server.takeRequest(1, TimeUnit.SECONDS);
            assertThat(lookup).isNotNull();
            assertThat(lookup.getMethod()).isEqualTo("GET");
            assertThat(lookup.getHeader("Authorization")).isEqualTo("Bearer test-key");
            assertThat(lookup.getRequestUrl().encodedPath()).isEqualTo("/apiw/w/7/payment");
            assertThat(lookup.getRequestUrl().queryParameter("orderId")).isEqualTo(orderId);
            assertThat(lookup.getRequestUrl().querySize()).isEqualTo(1);

            Result<String> ambiguity = client.findPaymentUuidByOrderId(orderId);
            assertThat(ambiguity.isFailed()).isTrue();
            assertThat(ambiguity.getCode()).isEqualTo("PAYMENT_AMBIGUOUS");
        }
    }
}
