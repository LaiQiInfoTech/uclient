package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.ipdeep.IpdeepCredential;
import dev.w0fv1.uclient.value.karvl.KarvlLogin;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.w0fv1.uclient.operation.UserverIpdeepOperation;
import static org.assertj.core.api.Assertions.assertThat;

class UserverThirdPartyTest {
    @Test
    void keepsPlatformCredentialsPerOperationAndDoesNotFollowRedirects() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        CopyOnWriteArrayList<String> requests = new CopyOnWriteArrayList<String>();
        server.createContext("/apiw/w/7/third-party/", exchange -> {
            requests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI() + " "
                    + exchange.getRequestHeaders().getFirst("Authorization") + " "
                    + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String body;
            int status;
            if (exchange.getRequestURI().getPath().endsWith("/balance")) {
                body = "{\"code\":\"1\",\"data\":12.34,\"isf\":false}";
                status = 200;
            } else if (exchange.getRequestURI().getPath().endsWith("/destroy")) {
                body = "{\"code\":\"1\",\"data\":{\"service\":\"11111111-1111-1111-1111-111111111111\",\"status\":\"SUBMITTED\"},\"isf\":false}";
                status = 200;
            } else {
                body = "{\"code\":\"REDIRECT\",\"msg\":\"denied\",\"isf\":true}";
                status = 307;
                exchange.getResponseHeaders().set("Location", "/apiw/w/7/third-party/ipdeep/balance");
            }
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            Userver userver = new Userver(UserverConfig.builder().protocol("http")
                    .baseUrl("127.0.0.1:" + server.getAddress().getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-secret")).build());
            UserverIpdeepOperation first = userver.ipdeep(new IpdeepCredential("first-key", "first-secret"));
            UserverIpdeepOperation second = userver.ipdeep(new IpdeepCredential("second-key", "second-secret"));
            assertThat(first.balance().getData()).isEqualByComparingTo("12.34");
            assertThat(second.balance().isSuccess()).isTrue();
            assertThat(first.balance().isSuccess()).isTrue();
            assertThat(userver.karvl(new KarvlLogin("user@example.com", "password")).list().isFailed()).isTrue();
            java.util.UUID target=java.util.UUID.fromString("11111111-1111-1111-1111-111111111111");
            assertThat(userver.karvl(new KarvlLogin("user@example.com", "password")).destroy(target).getData().service()).isEqualTo(target);
            assertThat(requests).hasSize(5);
            assertThat(requests.get(4)).contains("POST /apiw/w/7/third-party/karvl/destroy Basic c2l0ZTpzaXRlLXNlY3JldA==",target.toString(),"user@example.com");
            assertThat(requests.get(0)).contains("POST /apiw/w/7/third-party/ipdeep/balance Basic c2l0ZTpzaXRlLXNlY3JldA==", "first-key").doesNotContain("second-key");
            assertThat(requests.get(1)).contains("second-key").doesNotContain("first-key");
            assertThat(requests.get(2)).contains("first-key").doesNotContain("second-key");
            assertThat(requests.get(3)).contains("/karvl/list", "user@example.com");
        } finally { server.stop(0); }
    }
}
