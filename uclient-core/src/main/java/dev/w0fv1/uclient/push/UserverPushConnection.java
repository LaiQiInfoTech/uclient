package dev.w0fv1.uclient.push;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.function.BiPredicate;

public final class UserverPushConnection implements AutoCloseable {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private volatile WebSocket active;
    private final Thread worker;

    private UserverPushConnection(URI origin, String scope, String apiKey, BiPredicate<String, JsonNode> handler) {
        String scheme = "wss";
        if ("http".equalsIgnoreCase(origin.getScheme()) || "ws".equalsIgnoreCase(origin.getScheme())) {
            scheme = "ws";
        }
        URI url = URI.create(scheme + "://" + origin.getRawAuthority() + "/ws/userver/push");
        worker = Thread.startVirtualThread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                Listener listener = new Listener(scope, apiKey, handler);
                try {
                    java.util.concurrent.CompletableFuture<WebSocket> connecting = HTTP.newWebSocketBuilder()
                            .connectTimeout(Duration.ofSeconds(10)).buildAsync(url, listener);
                    try {
                        active = connecting.get();
                    } catch (InterruptedException stopped) {
                        connecting.thenAccept(WebSocket::abort);
                        throw stopped;
                    }
                    if (listener.finished.get()) {
                        return;
                    }
                    Thread.sleep(Duration.ofSeconds(2));
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException failure) {
                    try {
                        Thread.sleep(Duration.ofSeconds(2));
                    } catch (InterruptedException stopped) {
                        Thread.currentThread().interrupt();
                    }
                } finally {
                    if (active != null) {
                        active.abort();
                    }
                }
            }
        });
    }

    public static UserverPushConnection connect(URI origin, String scope, String apiKey,
                                                BiPredicate<String, JsonNode> handler) {
        return new UserverPushConnection(origin, scope, apiKey, handler);
    }

    @Override
    public void close() {
        worker.interrupt();
        WebSocket socket = active;
        if (socket != null) {
            socket.abort();
        }
    }

    private static final class Listener implements WebSocket.Listener {
        private final java.util.concurrent.CompletableFuture<Boolean> finished = new java.util.concurrent.CompletableFuture<>();
        private final String handshake;
        private final BiPredicate<String, JsonNode> handler;
        private final StringBuilder buffer = new StringBuilder();
        private boolean websocketMode;

        private Listener(String scope, String apiKey, BiPredicate<String, JsonNode> handler) {
            this.handshake = JSON.writeValueAsString(Map.of("scope", scope, "authorization", "Bearer " + apiKey));
            this.handler = handler;
        }

        @Override
        public void onOpen(WebSocket socket) {
            socket.sendText(handshake, true).whenComplete((sent, failure) -> {
                if (failure == null) {
                    socket.request(1);
                } else {
                    finished.complete(false);
                }
            });
        }

        @Override
        public CompletionStage<?> onText(WebSocket socket, CharSequence fragment, boolean last) {
            buffer.append(fragment);
            if (!last) {
                socket.request(1);
                return null;
            }
            try {
                JsonNode frame = JSON.readTree(buffer.toString());
                if (!websocketMode) {
                    String mode = frame.path("mode").asString();
                    if ("HTTP_CALLBACK".equals(mode)) {
                        finished.complete(true);
                        return socket.sendClose(WebSocket.NORMAL_CLOSURE, "");
                    }
                    if (!"WEBSOCKET".equals(mode)) {
                        finished.complete(false);
                        return socket.sendClose(1002, "");
                    }
                    websocketMode = true;
                    socket.request(1);
                    return null;
                }
                boolean success;
                try {
                    success = handler.test(frame.path("type").asString(), frame.path("data"));
                } catch (RuntimeException failed) {
                    success = false;
                }
                return socket.sendText(JSON.writeValueAsString(Map.of("id", frame.path("id").asString(), "success", success)), true)
                        .whenComplete((sent, failure) -> {
                            if (failure == null) {
                                socket.request(1);
                            } else {
                                finished.complete(false);
                            }
                        });
            } catch (RuntimeException invalid) {
                finished.complete(false);
                return socket.sendClose(1002, "");
            } finally {
                buffer.setLength(0);
            }
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
            finished.complete(false);
            return null;
        }

        @Override
        public void onError(WebSocket socket, Throwable failure) {
            finished.complete(false);
        }
    }
}
