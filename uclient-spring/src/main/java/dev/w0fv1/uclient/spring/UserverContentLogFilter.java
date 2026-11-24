package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.util.HttpContentLogPolicy;
import dev.w0fv1.uclient.util.HttpContentLogText;
import dev.w0fv1.uclient.value.Result;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

public final class UserverContentLogFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(UserverContentLogFilter.class);
    private static final Set<String> TEXT_TYPES = Set.of("application/json", "application/xml", "application/x-www-form-urlencoded", "text/");
    private static final Pattern JSON_SECRET = Pattern.compile(
            "(?i)(\\\"(?:password|token|secret|code|authorization|cookie|session)\\\"\\s*:\\s*)\\\"(?:\\\\.|[^\\\"])*\\\"");
    private static final Pattern FORM_SECRET = Pattern.compile(
            "(?i)(^|&)(password|token|secret|code|authorization|cookie|session)=[^&]*");
    private final Userver site;
    private final ExecutorService submissionExecutor;

    public UserverContentLogFilter(Userver site) {
        this.site = site;
        submissionExecutor = new ThreadPoolExecutor(
                1,
                4,
                60,
                TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(128),
                Thread.ofVirtual().name("userver-content-log-", 0).factory(),
                new ThreadPoolExecutor.AbortPolicy());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (site == null) {
            return true;
        }
        String path = request.getRequestURI();
        if (!HttpContentLogPolicy.shouldCapturePath(path)) {
            return true;
        }
        return site.web().isContentLogPathExcluded(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper cachedRequest = request instanceof ContentCachingRequestWrapper wrapper
                ? wrapper
                : new ContentCachingRequestWrapper(request, Integer.MAX_VALUE);
        ContentCachingResponseWrapper cachedResponse = new ContentCachingResponseWrapper(response);
        long started = System.nanoTime();
        Throwable failure = null;
        try {
            filterChain.doFilter(cachedRequest, cachedResponse);
        } catch (Throwable throwable) {
            failure = throwable;
        } finally {
            CreateHttpContentLog contentLog = null;
            if (failure == null && HttpContentLogPolicy.shouldRecord(request.getRequestURI(), cachedResponse.getStatus())) {
                byte[] responseBytes = cachedResponse.getContentAsByteArray();
                contentLog = buildLog(cachedRequest, cachedResponse, responseBytes, started);
            }
            cachedResponse.copyBodyToResponse();
            if (contentLog != null) {
                submit(contentLog, request.getMethod(), request.getRequestURI());
            }
        }
        if (failure instanceof IOException exception) {
            throw exception;
        }
        if (failure instanceof ServletException exception) {
            throw exception;
        }
        if (failure instanceof RuntimeException exception) {
            throw exception;
        }
        if (failure instanceof Error error) {
            throw error;
        }
    }

    @Override
    public void destroy() {
        submissionExecutor.shutdown();
        try {
            if (!submissionExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
                submissionExecutor.shutdownNow();
            }
        } catch (InterruptedException exception) {
            submissionExecutor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private void submit(CreateHttpContentLog contentLog, String method, String path) {
        try {
            submissionExecutor.execute(() -> {
                try {
                    Result<Void> result = site.createHttpContentLog(contentLog);
                    if (result.isFailed()) {
                        log.error(
                                "Userver HTTP content log submission failed: method={}, path={}, code={}, message={}",
                                method,
                                path,
                                result.getCode(),
                                result.getMessage());
                    }
                } catch (RuntimeException exception) {
                    log.error("Userver HTTP content log submission failed: method={}, path={}", method, path, exception);
                }
            });
        } catch (RuntimeException exception) {
            log.error("Userver HTTP content log submission rejected: method={}, path={}", method, path, exception);
        }
    }

    private CreateHttpContentLog buildLog(
            ContentCachingRequestWrapper request,
            ContentCachingResponseWrapper response,
            byte[] responseBytes,
            long started) {
        byte[] requestBytes = request.getContentAsByteArray();
        if (requestBytes.length == 0 && isForm(request.getContentType())) {
            requestBytes = encodeForm(request.getParameterMap()).getBytes(StandardCharsets.UTF_8);
        }
        CreateHttpContentLog result = new CreateHttpContentLog();
        result.setTraceId(firstNonBlank(request.getHeader("X-Trace-Id"), request.getHeader("Trace-Id")));
        result.setMethod(request.getMethod());
        result.setPath(request.getRequestURI());
        result.setQuery(maskForm(request.getQueryString()));
        result.setSourceIp(request.getRemoteAddr());
        result.setSourcePort(request.getRemotePort());
        result.setTargetHost(request.getServerName());
        result.setTargetPort(request.getServerPort());
        result.setRequestContentType(request.getContentType());
        result.setRequestBody(textBody(requestBytes, request.getContentType(), request.getCharacterEncoding()));
        result.setRequestSize((long) requestBytes.length);
        result.setRequestSha256(sha256(requestBytes));
        result.setResponseStatus(response.getStatus());
        result.setResponseContentType(response.getContentType());
        result.setResponseBody(textBody(responseBytes, response.getContentType(), response.getCharacterEncoding()));
        result.setResponseSize((long) responseBytes.length);
        result.setResponseSha256(sha256(responseBytes));
        result.setDurationMillis((System.nanoTime() - started) / 1_000_000L);
        result.setOccurredAt(OffsetDateTime.now());
        return result;
    }

    private String textBody(byte[] bytes, String contentType, String encoding) {
        if (bytes.length == 0 || !isText(contentType)) {
            return null;
        }
        Charset charset;
        try {
            charset = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
        } catch (RuntimeException ignored) {
            charset = StandardCharsets.UTF_8;
        }
        String value = new String(bytes, charset);
        if (contentType.toLowerCase(Locale.ROOT).startsWith("application/x-www-form-urlencoded")) {
            value = maskForm(value);
        } else {
            value = JSON_SECRET.matcher(value).replaceAll("$1\"[REDACTED]\"");
        }
        return HttpContentLogText.escapeNullCharacters(value);
    }

    private boolean isText(String contentType) {
        if (contentType == null) {
            return false;
        }
        String normalized = contentType.toLowerCase(Locale.ROOT);
        return TEXT_TYPES.stream().anyMatch(normalized::startsWith);
    }

    private boolean isForm(String contentType) {
        return contentType != null
                && contentType.toLowerCase(Locale.ROOT).startsWith("application/x-www-form-urlencoded");
    }

    private String encodeForm(Map<String, String[]> parameters) {
        StringBuilder result = new StringBuilder();
        parameters.forEach((name, values) -> {
            String[] actualValues = values == null || values.length == 0 ? new String[]{""} : values;
            for (String value : actualValues) {
                if (!result.isEmpty()) {
                    result.append('&');
                }
                result.append(URLEncoder.encode(name, StandardCharsets.UTF_8))
                        .append('=')
                        .append(URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8));
            }
        });
        return result.toString();
    }

    private String maskForm(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }
        return FORM_SECRET.matcher(value).replaceAll("$1$2=[REDACTED]");
    }

    private String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private String firstNonBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second == null || second.isBlank() ? null : second;
    }
}
