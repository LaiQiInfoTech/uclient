package dev.w0fv1.uclient.client;

import dev.w0fv1.uclient.value.IResponse;
import okhttp3.Response;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

final class UserverResponseDecoder {
    private UserverResponseDecoder() {
    }

    static <T> IResponse<T> decode(Response response, ObjectMapper mapper, JavaType dataType) throws IOException {
        String body = response.body() == null ? "" : response.body().string();
        if (body.isBlank()) {
            return response.isSuccessful()
                    ? IResponse.success(null)
                    : IResponse.fail(String.valueOf(response.code()), response.message());
        }
        JavaType responseType = mapper.getTypeFactory().constructParametricType(IResponse.class, dataType);
        IResponse<T> parsed;
        try {
            parsed = mapper.readValue(body, responseType);
        } catch (JacksonException failure) {
            return invalid(response.code(), body, failure);
        }
        if (parsed == null || parsed.getCode() == null || parsed.getCode().isBlank()) {
            return invalid(response.code(), body, null);
        }
        if (!response.isSuccessful() && !parsed.isFailed()) {
            return IResponse.fail(String.valueOf(response.code()), response.message(), parsed.getData());
        }
        return parsed;
    }

    private static <T> IResponse<T> invalid(int status, String body, Throwable failure) {
        InvalidResponse cause = new InvalidResponse(status, body, failure);
        LoggerFactory.getLogger(UserverResponseDecoder.class).warn("Userver HTTP 响应格式无效 status={}", status, cause);
        String code = status >= 200 && status < 300 ? "INVALID_RESPONSE" : String.valueOf(status);
        return IResponse.failWithCause(code, "Userver 响应格式无效", cause);
    }

    static final class InvalidResponse extends IllegalStateException {
        private final transient String responseBody;

        InvalidResponse(int status, String responseBody, Throwable cause) {
            super("Userver HTTP " + status + " 响应格式无效", cause);
            this.responseBody = responseBody;
        }

        String responseBody() {
            return responseBody;
        }
    }
}
