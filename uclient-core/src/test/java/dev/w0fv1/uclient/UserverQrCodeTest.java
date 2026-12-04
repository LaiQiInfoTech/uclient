package dev.w0fv1.uclient;

import com.sun.net.httpserver.HttpServer;
import dev.w0fv1.uclient.value.QrCodeOptions;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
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
            assertThat(authorization.get()).isNull();
            assertThatThrownBy(() -> client.qrCodeUrl("  ")).isInstanceOf(IllegalArgumentException.class);
            server.removeContext("/public/qrcode.png");
            assertThatThrownBy(() -> client.generateQrCode(content)).hasMessageContaining("404");
        } finally {
            server.stop(0);
        }
    }
}
