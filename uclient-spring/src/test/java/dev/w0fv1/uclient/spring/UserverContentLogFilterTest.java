package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.value.Result;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverContentLogFilterTest {

    private final UserverSite site = mock(UserverSite.class);
    private final UserverContentLogFilter filter = new UserverContentLogFilter(site);

    @Test
    void capturesAndMasksTextRequestAndResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/order");
        request.setContentType("application/json");
        request.setContent("{\"name\":\"tester\",\"password\":\"secret\"}".getBytes(StandardCharsets.UTF_8));
        request.setRemoteAddr("203.0.113.8");
        request.setRemotePort(45210);
        request.setServerName("example.com");
        request.setServerPort(443);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.createHttpContentLog(any())).thenReturn(Result.success(null));

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> {
            wrappedRequest.getInputStream().readAllBytes();
            wrappedResponse.setContentType("application/json");
            wrappedResponse.getWriter().write("{\"token\":\"response-token\",\"ok\":true}");
        });

        ArgumentCaptor<CreateHttpContentLog> captor = ArgumentCaptor.forClass(CreateHttpContentLog.class);
        verify(site).createHttpContentLog(captor.capture());
        CreateHttpContentLog log = captor.getValue();
        assertThat(log.getPath()).isEqualTo("/api/order");
        assertThat(log.getRequestBody()).contains("tester").doesNotContain("secret");
        assertThat(log.getResponseBody()).contains("\"ok\":true").doesNotContain("response-token");
        assertThat(log.getSourceIp()).isEqualTo("203.0.113.8");
        assertThat(response.getContentAsString()).contains("\"ok\":true");
    }

    @Test
    void excludesUserverInfrastructureEndpoints() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/apiw/w/1/http_content_log");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("ok"));

        verify(site, never()).createHttpContentLog(any());
        assertThat(response.getContentAsString()).isEqualTo("ok");
    }

    @Test
    void capturesAndMasksFormParameters() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/guest_message");
        request.setContentType("application/x-www-form-urlencoded");
        request.addParameter("type", "REPORT");
        request.addParameter("message", "test");
        request.addParameter("token", "secret");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.createHttpContentLog(any())).thenReturn(Result.success(null));

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) ->
                wrappedRequest.getParameter("message"));

        ArgumentCaptor<CreateHttpContentLog> captor = ArgumentCaptor.forClass(CreateHttpContentLog.class);
        verify(site).createHttpContentLog(captor.capture());
        assertThat(captor.getValue().getRequestBody())
                .contains("type=REPORT", "message=test", "token=[REDACTED]")
                .doesNotContain("token=secret");
    }
}
