package cn.firco.uclient;

import com.sun.net.httpserver.HttpServer;
import cn.firco.uclient.value.QrCodeOptions;
import cn.firco.uclient.value.UserverWebsiteCredential;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserverQrCodeTest {
    @Test
    void buildsAnEncodedImageUrlAndDownloadsPngWithoutSiteCredentials() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jX1sAAAAASUVORK5CYII=");
        AtomicReference<String> authorization = new AtomicReference<>();
        server.createContext("/public/qrcode.png", exchange -> {
            authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.getResponseHeaders().set("Content-Type", "image/png");
            exchange.sendResponseHeaders(200, png.length);
            try (exchange) {
                exchange.getResponseBody().write(png);
            }
        });
        server.start();
        try {
            String origin = "http://127.0.0.1:" + server.getAddress().getPort();
            Userver client = new Userver(UserverConfig.builder().protocol("http")
                    .baseUrl("example.test").apiUrl(origin + "/public").build());
            String content = "微信 &+#%";
            okhttp3.HttpUrl url = okhttp3.HttpUrl.get(client.qrCodeUrl(content));
            assertThat(url.encodedPath()).isEqualTo("/public/qrcode.png");
            assertThat(url.queryParameter("content")).isEqualTo(content);
            assertThat(url.queryParameter("style")).isEqualTo("a2");
            QrCodeOptions options = new QrCodeOptions(QrCodeOptions.Style.A1, QrCodeOptions.Background.TRANSPARENT);
            assertThat(client.qrCodeUrl(content, options)).contains("style=a1", "background=transparent");
            assertThat(client.generateQrCode(content, options)).isEqualTo(png);
            QrCodeOptions colored = QrCodeOptions.withColors(QrCodeOptions.Style.A2, "#421875", "F1E7FF");
            okhttp3.HttpUrl coloredUrl = okhttp3.HttpUrl.get(client.qrCodeUrl(content, colored));
            assertThat(coloredUrl.queryParameter("foreground")).isEqualTo("421875");
            assertThat(coloredUrl.queryParameter("background")).isEqualTo("f1e7ff");
            assertThatThrownBy(() -> QrCodeOptions.withColors(QrCodeOptions.Style.A2, "purple", "transparent"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(authorization.get()).isNull();
            assertThatThrownBy(() -> client.qrCodeUrl("  ")).isInstanceOf(IllegalArgumentException.class);
            server.removeContext("/public/qrcode.png");
            assertThatThrownBy(() -> client.generateQrCode(content)).hasMessageContaining("404");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void postsImageAsMultipartAndReadsDecodedStrings() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        AtomicReference<String> captured = new AtomicReference<>();
        server.createContext("/website/w/7/file/qrcode/decode", exchange -> {
            try (exchange) {
                captured.set(exchange.getRequestMethod() + "\n" + exchange.getRequestHeaders().getFirst("Content-Type")
                        + "\n" + exchange.getRequestHeaders().getFirst("Authorization")
                        + "\n" + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
                byte[] response = "{\"code\":\"1\",\"msg\":\"no error\",\"isf\":false,\"data\":[\"one\",\"two\"]}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
            }
        });
        server.start();
        try {
            String origin = "http://127.0.0.1:" + server.getAddress().getPort();
            Userver client = new Userver(UserverConfig.builder().protocol("http")
                    .baseUrl("example.test").apiwUrl(origin + "/website")
                    .websiteCredential(new UserverWebsiteCredential(7L, "website", "site-key")).build());
            assertThat(client.decodeQrCode(new byte[]{65, 66, 67}).getData()).containsExactly("one", "two");
            assertThat(captured.get()).startsWith("POST\nmultipart/form-data;").contains("Bearer site-key", "name=\"image\"", "ABC");
        } finally {
            server.stop(0);
        }
    }
}
