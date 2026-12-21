package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.dto.article.ArticleInput;
import dev.w0fv1.uclient.value.UserverWebsiteCredential;
import dev.w0fv1.uclient.value.article.ArticlePublication;
import dev.w0fv1.uclient.value.article.ArticleVisibility;
import org.junit.jupiter.api.Test;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.article.ArticleView;
import static org.assertj.core.api.Assertions.assertThat;

class UserverArticleTest {
    @Test
    void articleOperationUsesWebsiteCredentialsAndDeserializesSharedContract() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> request = new AtomicReference<String>();
        AtomicReference<String> credential = new AtomicReference<String>();
        server.createContext("/apiw/w/7/article", exchange -> {
            request.set(exchange.getRequestMethod() + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            credential.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = "{\"code\":\"1\",\"msg\":\"ok\",\"isf\":false,\"data\":{\"uuid\":\"article-uuid\",\"title\":\"Guide\",\"markdown\":\"# Intro\",\"categoryUuid\":\"category\",\"authorAccessId\":\"author\",\"visibility\":\"PUBLIC\",\"publication\":\"DRAFT\",\"sortOrder\":0,\"readingUrl\":\"/pagew/w/7/article/article-uuid\",\"updatedTime\":null}}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            UserverConfig config = UserverConfig.builder().protocol("http").baseUrl("127.0.0.1:" + server.getAddress().getPort())
                    .websiteCredential(new UserverWebsiteCredential(7L, "site", "site-secret")).userTokenSecret("token-secret").build();
            Result<ArticleView> result = new Userver(config).article().save(null, new ArticleInput("Guide", "# Intro", "category", ArticleVisibility.PUBLIC, ArticlePublication.DRAFT, null, 0));
            assertThat(result.isSuccess()).withFailMessage(result.getMessage()).isTrue();
            assertThat(result.getData().publication()).isEqualTo(ArticlePublication.DRAFT);
            assertThat(credential.get()).isEqualTo("Basic c2l0ZTpzaXRlLXNlY3JldA==");
            assertThat(request.get()).startsWith("POST ").contains("# Intro", "PUBLIC");
        } finally { server.stop(0); }
    }
}
