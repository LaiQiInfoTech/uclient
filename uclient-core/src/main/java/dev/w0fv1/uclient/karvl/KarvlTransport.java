package dev.w0fv1.uclient.karvl;

import dev.w0fv1.uclient.value.karvl.KarvlException;
import okhttp3.Cookie;
import okhttp3.FormBody;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okio.BufferedSink;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import org.jsoup.nodes.Document;

final class KarvlTransport {
    private static final Logger log = LoggerFactory.getLogger(KarvlTransport.class);
    static final String USER_AGENT = "KarvlClient/1.0";
    private final HttpUrl baseUrl;
    private final OkHttpClient http;
    private final OkHttpClient readHttp;

    private enum RequestSemantics {
        READ, AUTHENTICATE, MUTATE
    }

    KarvlTransport() {
        this(HttpUrl.get("https://cloud.karvl.com/"));
    }

    KarvlTransport(HttpUrl baseUrl) {
        this.baseUrl = baseUrl;
        this.http = new OkHttpClient.Builder()
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(30))
                .callTimeout(Duration.ofSeconds(45))
                .build();
        this.readHttp = http.newBuilder().retryOnConnectionFailure(true).build();
    }

    Session open(KarvlAuthorization authorization) {
        return new Session(authorization);
    }

    final class Session {
        private KarvlAuthorization authorization;

        private Session(KarvlAuthorization authorization) {
            this.authorization = authorization;
        }

        KarvlAuthorization authorization() {
            if (authorization == null) {
                throw new KarvlException("AUTH_EXPIRED", "Karvl 授权已失效，请重新登录");
            }
            return authorization;
        }

        KarvlAuthorization authorizationOrNull() {
            return authorization;
        }

        Page get(String path) {
            return exchange(path, null, RequestSemantics.READ);
        }

        Page query(String path, Map<String, String> fields) {
            return exchange(path, fields, RequestSemantics.READ);
        }

        Page authenticate(String path, Map<String, String> fields) {
            return exchange(path, fields, RequestSemantics.AUTHENTICATE);
        }

        Page mutate(String path, Map<String, String> fields) {
            return exchange(path, fields, RequestSemantics.MUTATE);
        }

        private Page exchange(String path, Map<String, String> fields, RequestSemantics semantics) {
            boolean mutation = semantics == RequestSemantics.MUTATE;
            HttpUrl url = baseUrl.resolve(path);
            if (url == null) {
                throw KarvlException.FormatChanged();
            }
            RequestBody body = null;
            if (fields != null) {
                FormBody.Builder form = new FormBody.Builder();
                fields.forEach(form::add);
                FormBody encoded = form.build();
                body = encoded;
                if (mutation) {
                    body = new RequestBody() {
                        @Override
                        public MediaType contentType() {
                            return encoded.contentType();
                        }

                        @Override
                        public long contentLength() {
                            return encoded.contentLength();
                        }

                        @Override
                        public boolean isOneShot() {
                            return true;
                        }

                        @Override
                        public void writeTo(BufferedSink sink) throws IOException {
                            encoded.writeTo(sink);
                        }
                    };
                }
            }
            for (int redirect = 0; redirect < 8; redirect++) {
                if (!url.scheme().equals(baseUrl.scheme()) || !url.host().equals(baseUrl.host())
                        || url.port() != baseUrl.port()) {
                    if (mutation) {
                        throw KarvlException.OutcomeUnknown();
                    }
                    throw new KarvlException("UPSTREAM_REDIRECT", "Karvl 返回了非预期站点的跳转");
                }
                Request.Builder builder = new Request.Builder().url(url)
                        .header("User-Agent", USER_AGENT)
                        .header("Accept", "application/json,text/html");
                if (authorization != null) {
                    builder.header("Cookie", "PHPSESSID=" + authorization.sessionId());
                }
                if (body != null) {
                    builder.post(body).header("Origin", baseUrl.toString().replaceAll("/$", ""))
                            .header("Referer", baseUrl.resolve(path).toString());
                }
                OkHttpClient requestClient = body == null || semantics == RequestSemantics.READ ? readHttp : http;
                try (Response response = requestClient.newCall(builder.build()).execute()) {
                    for (Cookie cookie : Cookie.parseAll(url, response.headers())) {
                        if (cookie.name().equals("PHPSESSID") && cookie.matches(baseUrl)) {
                            authorization = null;
                            if (cookie.expiresAt() > System.currentTimeMillis() && !cookie.value().isBlank()) {
                                authorization = new KarvlAuthorization(cookie.value());
                            }
                        }
                    }
                    if (response.isRedirect()) {
                        String location = response.header("Location");
                        if (location == null) {
                            if (mutation) {
                                throw KarvlException.OutcomeUnknown();
                            }
                            throw KarvlException.FormatChanged();
                        }
                        if (body != null && (response.code() == 307 || response.code() == 308)) {
                            if (mutation) {
                                throw KarvlException.OutcomeUnknown();
                            }
                            if (semantics == RequestSemantics.AUTHENTICATE) {
                                throw new KarvlException("UPSTREAM_REDIRECT", "Karvl 登录请求发生非预期跳转");
                            }
                        } else {
                            body = null;
                        }
                        url = url.resolve(location);
                        if (url == null) {
                            throw KarvlException.FormatChanged();
                        }
                        continue;
                    }
                    if (!response.isSuccessful()) {
                        if (mutation && response.code() >= 500) {
                            throw KarvlException.OutcomeUnknown();
                        }
                        if (response.code() == 401) {
                            throw new KarvlException("AUTH_EXPIRED", "Karvl 授权已失效，请重新登录");
                        }
                        throw new KarvlException("UPSTREAM_REJECTED", "Karvl 返回 HTTP " + response.code());
                    }
                    if (response.body() == null) {
                        if (mutation) {
                            throw KarvlException.OutcomeUnknown();
                        }
                        throw KarvlException.FormatChanged();
                    }
                    String content = response.body().string();
                    return new Page(url, content);
                } catch (IOException exception) {
                    log.warn("Karvl request failed: method={}, path={}",
                            builder.build().method(), url.encodedPath(), exception);
                    if (mutation) {
                        KarvlException failure = KarvlException.OutcomeUnknown();
                        failure.initCause(exception);
                        throw failure;
                    }
                    throw new KarvlException("UPSTREAM_UNAVAILABLE", "无法完成 Karvl 请求（"
                            + exception.getClass().getSimpleName() + "），请稍后重新查询", exception);
                }
            }
            if (mutation) {
                throw KarvlException.OutcomeUnknown();
            }
            throw new KarvlException("UPSTREAM_REDIRECT", "Karvl 跳转次数超过限制");
        }
    }

    record Page(HttpUrl url, String body) {
        void requireAuthenticated() {
            Document document = Jsoup.parse(body);
            if (url.encodedPath().startsWith("/login") || document.selectFirst("input[name=password]") != null) {
                throw new KarvlException("AUTH_EXPIRED", "Karvl 授权已失效，请重新登录");
            }
        }
    }
}
