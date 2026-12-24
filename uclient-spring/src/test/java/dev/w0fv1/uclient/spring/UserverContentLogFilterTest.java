package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.dto.CreateHttpContentLog;
import dev.w0fv1.uclient.value.Result;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserverContentLogFilterTest {

    private final Userver site = mock(Userver.class, org.mockito.Mockito.RETURNS_DEEP_STUBS);
    private final UserverContentLogFilter filter = new UserverContentLogFilter(site);

    @Test
    void excludesTrackingRequestBeforeCapturingContent() throws Exception {
        for (String path : new String[]{"/api/userver/track", "/api/bounty/userver/track", "/api/custom/bounty/userver/track"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("tracked"));
            assertThat(response.getContentAsString()).isEqualTo("tracked");
        }
        verify(site, never()).createHttpContentLog(any());
    }

    @Test
    void excludesFailedResponses() throws Exception {
        for (int status : new int[]{400, 404, 500}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/missing");
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> {
                ((HttpServletResponse) wrappedResponse).setStatus(status);
                wrappedResponse.getWriter().write("failure");
            });

            assertThat(response.getStatus()).isEqualTo(status);
            assertThat(response.getContentAsString()).isEqualTo("failure");
        }
        verify(site, never()).createHttpContentLog(any());
    }

    @Test
    void excludesRequestsThatThrowBeforeSettingFailureStatus() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/order");
        MockHttpServletResponse response = new MockHttpServletResponse();

        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> {
                    throw new IllegalStateException("failed");
                }));

        verify(site, never()).createHttpContentLog(any());
    }

    @Test
    void retainsRedirectResponses() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/order");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.createHttpContentLog(any())).thenReturn(Result.success(null));

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) ->
                ((HttpServletResponse) wrappedResponse).sendRedirect("/order/1"));

        ArgumentCaptor<CreateHttpContentLog> captor = ArgumentCaptor.forClass(CreateHttpContentLog.class);
        verify(site, timeout(1000)).createHttpContentLog(captor.capture());
        assertThat(captor.getValue().getResponseStatus()).isEqualTo(302);
    }

    @Test
    void retainsWebSocketUpgradeResponses() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/events/ws");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.createHttpContentLog(any())).thenReturn(Result.success(null));

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) ->
                ((HttpServletResponse) wrappedResponse).setStatus(101));

        ArgumentCaptor<CreateHttpContentLog> captor = ArgumentCaptor.forClass(CreateHttpContentLog.class);
        verify(site, timeout(1000)).createHttpContentLog(captor.capture());
        assertThat(captor.getValue().getResponseStatus()).isEqualTo(101);
    }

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
        verify(site, timeout(1000)).createHttpContentLog(captor.capture());
        CreateHttpContentLog log = captor.getValue();
        assertThat(log.getPath()).isEqualTo("/api/order");
        assertThat(log.getRequestBody()).contains("tester").doesNotContain("secret");
        assertThat(log.getResponseBody()).contains("\"ok\":true").doesNotContain("response-token");
        assertThat(log.getSourceIp()).isEqualTo("203.0.113.8");
        assertThat(response.getContentAsString()).contains("\"ok\":true");
    }

    @Test
    void escapesNullCharactersInCapturedBodiesWithoutChangingResponse() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/content");
        request.setContentType("text/plain");
        request.setContent(new byte[]{'r', 0, 'q'});
        MockHttpServletResponse response = new MockHttpServletResponse();
        byte[] responseBody = new byte[]{'a', 0, 'b'};
        when(site.createHttpContentLog(any())).thenReturn(Result.success(null));

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> {
            wrappedRequest.getInputStream().readAllBytes();
            wrappedResponse.setContentType("text/plain");
            wrappedResponse.getOutputStream().write(responseBody);
        });

        ArgumentCaptor<CreateHttpContentLog> captor = ArgumentCaptor.forClass(CreateHttpContentLog.class);
        verify(site, timeout(1000)).createHttpContentLog(captor.capture());
        assertThat(captor.getValue().getRequestBody()).isEqualTo("r\\u0000q");
        assertThat(captor.getValue().getResponseBody()).isEqualTo("a\\u0000b");
        assertThat(response.getContentAsByteArray()).containsExactly(responseBody);
    }

    @Test
    void excludesUserverInfrastructureEndpoints() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/apiw/w/1/event-log/http-content-log");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.web().isContentLogPathExcluded("/apiw/w/1/event-log/http-content-log")).thenReturn(true);

        filter.doFilter(request, response, (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("ok"));

        verify(site, never()).createHttpContentLog(any());
        assertThat(response.getContentAsString()).isEqualTo("ok");
    }

    @Test
    void excludesPageAndStaticResourceRequests() throws Exception {
        for (String path : new String[]{"/manage/", "/page/index", "/uauth/assets/index.css"}) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
            MockHttpServletResponse response = new MockHttpServletResponse();

            filter.doFilter(request, response,
                    (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("page"));

            assertThat(response.getContentAsString()).isEqualTo("page");
        }

        verify(site.web(), never()).isContentLogPathExcluded(any());
        verify(site, never()).createHttpContentLog(any());
    }

    @Test
    void doesNotTreatAnApiPrefixLookalikeAsAnApiRequest() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/apiary/catalog");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response,
                (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("page"));

        verify(site.web(), never()).isContentLogPathExcluded(any());
        verify(site, never()).createHttpContentLog(any());
        assertThat(response.getContentAsString()).isEqualTo("page");
    }

    @Test
    void excludesApplicationConfiguredContentLogPaths() throws Exception {
        String path = "/api/clash/node/0123456789abcdef0123456789abcdef/authorization";
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.web().isContentLogPathExcluded(path)).thenReturn(true);

        filter.doFilter(request, response,
                (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("ok"));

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
        verify(site, timeout(1000)).createHttpContentLog(captor.capture());
        assertThat(captor.getValue().getRequestBody())
                .contains("type=REPORT", "message=test", "token=[REDACTED]")
                .doesNotContain("token=secret");
    }

    @Test
    void doesNotBlockTheBusinessResponseWhileUserverIsSlow() throws Exception {
        CountDownLatch submissionStarted = new CountDownLatch(1);
        CountDownLatch releaseSubmission = new CountDownLatch(1);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/ping");
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(site.createHttpContentLog(any())).thenAnswer(invocation -> {
            submissionStarted.countDown();
            releaseSubmission.await(5, TimeUnit.SECONDS);
            return Result.success(null);
        });

        try {
            long started = System.nanoTime();
            filter.doFilter(request, response,
                    (wrappedRequest, wrappedResponse) -> wrappedResponse.getWriter().write("pong"));

            assertThat(submissionStarted.await(1, TimeUnit.SECONDS)).isTrue();
            assertThat(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started)).isLessThan(1000);
            assertThat(response.getContentAsString()).isEqualTo("pong");
        } finally {
            releaseSubmission.countDown();
        }
    }
}
