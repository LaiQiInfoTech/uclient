package dev.w0fv1.uclient.push;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.function.BiPredicate;

public final class UserverPushConnection implements AutoCloseable {
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private volatile WebSocket active;
    private final Thread worker;

    private UserverPushConnection(URI origin, String scope, String authorization, BiPredicate<String, JsonNode> handler) {
        String scheme = "wss";
        if ("http".equalsIgnoreCase(origin.getScheme()) || "ws".equalsIgnoreCase(origin.getScheme())) {
            scheme = "ws";
        }
        URI url = URI.create(scheme + "://" + origin.getRawAuthority() + "/ws/userver/push");
        worker = Thread.startVirtualThread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                Listener listener = new Listener(scope, authorization, handler);
                try {
                    CompletableFuture<WebSocket> connecting = HTTP.newWebSocketBuilder()
                            .connectTimeout(Duration.ofSeconds(10)).buildAsync(url, listener);
                    try {
                        active = connecting.get();
                    } catch (InterruptedException stopped) {
                        connecting.thenAccept(WebSocket::abort);
                        throw stopped;
                    }
                    listener.finished.get();
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException failure) {
                    System.getLogger(UserverPushConnection.class.getName())
                            .log(System.Logger.Level.DEBUG, "Userver push connection failed", failure);
                } finally {
                    if (active != null) {
                        active.abort();
                        active = null;
                    }
                }
                try {
                    Thread.sleep(Duration.ofSeconds(2));
                } catch (InterruptedException stopped) {
                    Thread.currentThread().interrupt();
                }
            }
        });
    }

    public static UserverPushConnection connect(URI origin, String scope, String authorization,
                                                BiPredicate<String, JsonNode> handler) {
        return new UserverPushConnection(origin, scope, authorization, handler);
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
        private final CompletableFuture<Void> finished = new CompletableFuture<>();
        private final String handshake;
        private final BiPredicate<String, JsonNode> handler;
        private final StringBuilder buffer = new StringBuilder();

        private Listener(String scope, String authorization, BiPredicate<String, JsonNode> handler) {
            this.handshake = JSON.writeValueAsString(Map.of("scope", scope, "authorization", authorization));
            this.handler = handler;
        }

        @Override
        public void onOpen(WebSocket socket) {
            socket.sendText(handshake, true).whenComplete((sent, failure) -> {
                if (failure == null) {
                    socket.request(1);
                } else {
                    finished.complete(null);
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
                if (!frame.path("id").isString() || !frame.path("type").isString() || !frame.has("data")) {
                    finished.complete(null);
                    socket.abort();
                    return null;
                }
                boolean success;
                try {
                    success = handler.test(frame.path("type").asString(), frame.path("data"));
                } catch (RuntimeException failed) {
                    System.getLogger(UserverPushConnection.class.getName()).log(System.Logger.Level.WARNING, "Userver push handler failed", failed);
                    success = false;
                }
                return socket.sendText(JSON.writeValueAsString(Map.of("id", frame.path("id").asString(), "success", success)), true)
                        .whenComplete((sent, failure) -> {
                            if (failure == null) {
                                socket.request(1);
                            } else {
                                finished.complete(null);
                            }
                        });
            } catch (RuntimeException invalid) {
                System.getLogger(UserverPushConnection.class.getName()).log(System.Logger.Level.WARNING, "Invalid Userver push frame", invalid);
                finished.completeExceptionally(invalid);
                socket.abort();
                return null;
            } finally {
                buffer.setLength(0);
            }
        }

        @Override
        public CompletionStage<?> onClose(WebSocket socket, int statusCode, String reason) {
            finished.complete(null);
            return null;
        }

        @Override
        public void onError(WebSocket socket, Throwable failure) {
            finished.complete(null);
        }
    }
}
