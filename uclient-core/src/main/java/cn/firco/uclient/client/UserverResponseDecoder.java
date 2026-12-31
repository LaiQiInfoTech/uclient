package cn.firco.uclient.client;

import cn.firco.uclient.value.IResponse;
import okhttp3.Response;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

final class UserverResponseDecoder {
    private UserverResponseDecoder() {
    }

    static <T> IResponse<T> decode(Response response, ObjectMapper mapper, JavaType dataType) throws IOException {
        String body = response.body() == null ? "" : response.body().string();
        IOException serverFailure = response.code() >= 500
                ? new IOException("Userver HTTP " + response.code()) : null;
        if (body.isBlank()) {
            return response.isSuccessful()
                    ? IResponse.success(null)
                    : IResponse.failWithCause(String.valueOf(response.code()), response.message(), serverFailure);
        }
        JavaType responseType = mapper.getTypeFactory().constructParametricType(IResponse.class, dataType);
        IResponse<T> parsed;
        JsonNode envelope;
        try {
            envelope = mapper.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(body);
            if (envelope == null || !envelope.isObject()) return invalid(response.code(), body, null);
            parsed = mapper.readerFor(responseType).readValue(envelope);
        } catch (JacksonException failure) {
            return invalid(response.code(), body, failure);
        }
        if (parsed == null || parsed.getCode() == null || parsed.getCode().isBlank()) {
            return invalid(response.code(), body, null);
        }
        if (!envelope.hasNonNull("isf") && !IResponse.WEB_SUCCESS_CODE.equals(parsed.getCode())) {
            parsed.setIsf(true);
        }
        if (!response.isSuccessful() && !parsed.isFailed()) {
            IResponse<T> failure = IResponse.failWithCause(String.valueOf(response.code()), response.message(), serverFailure);
            failure.setData(parsed.getData());
            return failure;
        }
        if (serverFailure != null) parsed.setCause(serverFailure);
        return parsed;
    }

    static <T> IResponse<T> decodeAi(Response response, ObjectMapper mapper, JavaType dataType) throws IOException {
        String body = response.body() == null ? "" : response.body().string();
        try {
            JsonNode payload = mapper.readTree(body);
            if (payload == null || !payload.isObject()) {
                return invalid(response.code(), body, null);
            }
            if (!response.isSuccessful()) {
                JsonNode error = payload.path("error");
                return IResponse.fail(error.path("code").asString(String.valueOf(response.code())),
                        error.path("message").asString(response.message()));
            }
            return IResponse.success(mapper.readerFor(dataType).readValue(payload));
        } catch (JacksonException failure) {
            return invalid(response.code(), body, failure);
        }
    }

    private static <T> IResponse<T> invalid(int status, String body, Throwable failure) {
        InvalidResponse cause = new InvalidResponse(status, body, failure);
        LoggerFactory.getLogger(UserverResponseDecoder.class).warn("Userver HTTP 响应格式无效 status={}", status, cause);
        String code = status >= 200 && status < 300 ? "INVALID_RESPONSE" : String.valueOf(status);
        return IResponse.failWithCause(code, "Userver 响应格式无效", cause);
    }

    static final class InvalidResponse extends IOException {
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
