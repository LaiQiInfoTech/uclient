package dev.w0fv1.uclient.client;

import dev.w0fv1.uclient.value.IResponse;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

class UserverResponseDecoderTest {
    @Test
    void serverErrorPreservesBusinessCodeAndMarksTransportOutcomeUncertain() throws IOException {
        IResponse<String> result = decode(503, """
                {"code":"PAYMENT_SERVER_FAILED","msg":"暂时无法确认支付","isf":true}
                """);
        assertThat(result.isFailed()).isTrue();
        assertThat(result.getCode()).isEqualTo("PAYMENT_SERVER_FAILED");
        assertThat(result.getMsg()).isEqualTo("暂时无法确认支付");
        assertThat(result.getCause()).isInstanceOf(IOException.class).hasMessage("Userver HTTP 503");
        assertThat(result.toResult("支付").getCause()).isSameAs(result.getCause());
    }

    @Test
    void codeOnlyFailureDoesNotBecomeSuccessfulNullData() throws IOException {
        IResponse<String> failure = decode(200, """
                {"code":"ACCOUNT_DENIED","msg":"账户不可用"}
                """);
        assertThat(failure.isFailed()).isTrue();
        assertThat(failure.getCode()).isEqualTo("ACCOUNT_DENIED");
        assertThat(failure.getCause()).isNull();

        IResponse<String> rejected = decode(503, """
                {"code":"PAYMENT_UNKNOWN","msg":"暂时无法确认支付"}
                """);
        assertThat(rejected.isFailed()).isTrue();
        assertThat(rejected.getCode()).isEqualTo("PAYMENT_UNKNOWN");
        assertThat(rejected.getCause()).isInstanceOf(IOException.class);
    }

    @Test
    void customExplicitSuccessAndLegacySuccessCodeRemainSuccessful() throws IOException {
        IResponse<String> custom = decode(200, """
                {"code":"SUPPRESSED","isf":false,"data":"value"}
                """);
        assertThat(custom.isFailed()).isFalse();
        assertThat(custom.getCode()).isEqualTo("SUPPRESSED");
        assertThat(custom.getData()).isEqualTo("value");
        assertThat(decode(200, """
                {"code":"1","data":"value"}
                """).isFailed()).isFalse();
    }

    private static IResponse<String> decode(int status, String body) throws IOException {
        JsonMapper mapper = JsonMapper.shared();
        try (Response response = new Response.Builder()
                .request(new Request.Builder().url("https://example.test/").build())
                .protocol(Protocol.HTTP_1_1).code(status).message("status")
                .body(ResponseBody.create(body, null)).build()) {
            return UserverResponseDecoder.decode(response, mapper, mapper.getTypeFactory().constructType(String.class));
        }
    }
}
