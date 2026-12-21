package dev.w0fv1.uclient;

import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.ShortLinkView;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class UserverShortLinkTest {
    @Test
    void createsShortLinkWithSiteApiKey() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setHeader("Content-Type", "application/json").setBody("""
                    {"code":"1","msg":"no error","isf":false,"data":{
                      "code":"2","shortUrl":"https://next.firco.cn/s/2",
                      "targetUrl":"https://next.firco.cn/manage/magent?view=task&task=abc&from=task-notification",
                      "createdTime":"2026-12-19T10:00:00Z"}}
                    """));
            server.start();
            String host = server.getHostName() + ":" + server.getPort();
            Userver client = new Userver(UserverConfig.builder()
                    .protocol("http").baseUrl(host)
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "secret"))
                    .build());
            String target = "https://next.firco.cn/manage/magent?view=task&task=abc&from=task-notification";

            Result<ShortLinkView> result = client.shortLinks().create(target);

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getData().code()).isEqualTo("2");
            assertThat(result.getData().shortUrl()).isEqualTo("https://next.firco.cn/s/2");
            assertThat(result.getData().targetUrl()).isEqualTo(target);
            assertThat(result.getData().createdTime()).isEqualTo(OffsetDateTime.parse("2026-12-19T10:00:00Z"));
            RecordedRequest request = server.takeRequest();
            assertThat(request.getMethod()).isEqualTo("POST");
            assertThat(request.getPath()).isEqualTo("/api/short-link");
            assertThat(request.getHeader("Authorization")).isEqualTo("Basic c2l0ZTpzZWNyZXQ=");
            assertThat(request.getBody().readUtf8()).isEqualTo("{\"targetUrl\":\"" + target + "\"}");
        }
    }
}
