package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.ResponseAttachment;
import dev.w0fv1.uclient.value.Result;
import dev.w0fv1.uclient.value.UserverAccessToken;
import dev.w0fv1.uclient.value.UserverAuthorization;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@ControllerAdvice
public final class UserverResponseAttachmentAdvice implements ResponseBodyAdvice<Object> {
    private final Clock clock;

    public UserverResponseAttachmentAdvice(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    public boolean supports(
            MethodParameter returnType,
            Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(
            Object body,
            MethodParameter returnType,
            MediaType selectedContentType,
            Class<? extends HttpMessageConverter<?>> selectedConverterType,
            ServerHttpRequest request,
            ServerHttpResponse response) {
        if (!(body instanceof IResponse<?> iResponse)
                || !(request instanceof ServletServerHttpRequest servletRequest)) {
            return body;
        }

        Object accessAttribute = servletRequest.getServletRequest()
                .getAttribute(UserverSiteAccessTokenArgumentResolver.ACCESS_ATTRIBUTE);
        if (!(accessAttribute instanceof UserverSiteAccessTokenArgumentResolver.ResolvedAccess access)
                || !access.auth().isAuthenticatedUser()) {
            return body;
        }

        AccessAuth auth = access.auth();
        Userver site = access.site();
        List<ResponseAttachment> attachments = new ArrayList<>();
        if (auth.getExpiresAt() != null) {
            Instant renewalStartsAt = auth.getExpiresAt()
                    .toInstant()
                    .minus(site.config().getAccessTokenRenewalWindow());
            if (!clock.instant().isBefore(renewalStartsAt)) {
                Result<UserverAuthorization> renewal = site.authorize(auth);
                if (renewal.isSuccess() && renewal.getData() != null) {
                    UserverAccessToken renewed = renewal.getData().getUserverAccessToken();
                    if (renewed != null) {
                        attachments.add(ResponseAttachment.accessToken(renewed.getAccessToken()));
                    }
                }
            }
        }
        attachments.addAll(site.web().takeAtt(auth.getAccessId()));
        if (attachments.isEmpty()) {
            return body;
        }

        iResponse.withAtt(attachments);
        response.getHeaders().setCacheControl("no-store");
        return body;
    }
}
