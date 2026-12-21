package dev.w0fv1.uclient.push;

import okhttp3.WebSocket;
import okhttp3.WebSocketListener;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.Test;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class UserverPushConnectionTest {
    @Test
    void receivesEventsAndAcknowledgesTheirHandlerResults() throws Exception {
        LinkedBlockingQueue<String> frames = new LinkedBlockingQueue<>();
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().withWebSocketUpgrade(new WebSocketListener() {
                @Override
                public void onMessage(WebSocket socket, String frame) {
                    frames.add(frame);
                    if (frame.contains("authorization")) {
                        socket.send("{\"id\":\"one\",\"type\":\"payment\",\"data\":{\"orderId\":1}}");
                        socket.send("{\"id\":\"two\",\"type\":\"unknown\",\"data\":{}}");
                    }
                }
            }));
            try (UserverPushConnection connection = UserverPushConnection.connect(server.url("/").uri(),
                    "7", "Basic c2l0ZTp0ZXN0LXNlY3JldA==", (type, data) -> type.equals("payment") && data.path("orderId").asInt() == 1)) {
                assertThat(frames.poll(5, TimeUnit.SECONDS)).contains("\"scope\":\"7\"", "Basic c2l0ZTp0ZXN0LXNlY3JldA==");
                assertThat(frames.poll(5, TimeUnit.SECONDS)).contains("\"id\":\"one\"", "\"success\":true");
                assertThat(frames.poll(5, TimeUnit.SECONDS)).contains("\"id\":\"two\"", "\"success\":false");
                assertThat(server.getRequestCount()).isOne();
            }
        }
    }
}
