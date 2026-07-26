package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.authorizer.AccessTokenUtils;
import dev.w0fv1.uclient.value.IResponse;
import dev.w0fv1.uclient.value.ResponseAttachment;
import dev.w0fv1.uclient.value.UserverAccessToken;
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
import java.util.List;
import java.util.Objects;

@ControllerAdvice
public final class UserverAccessTokenRenewalAdvice implements ResponseBodyAdvice<Object> {
    private final Clock clock;
    private final AccessTokenUtils tokenUtils;

    public UserverAccessTokenRenewalAdvice(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock is required");
        this.tokenUtils = new AccessTokenUtils(clock);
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

        Object authAttribute = servletRequest.getServletRequest()
                .getAttribute(UserverSiteAccessTokenArgumentResolver.AUTH_ATTRIBUTE);
        Object siteAttribute = servletRequest.getServletRequest()
                .getAttribute(UserverSiteAccessTokenArgumentResolver.SITE_ATTRIBUTE);
        if (!(authAttribute instanceof AccessAuth auth)
                || !(siteAttribute instanceof UserverSite site)
                || !auth.isAuthenticatedUser()
                || auth.getExpiresAt() == null) {
            return body;
        }

        Instant renewalStartsAt = auth.getExpiresAt()
                .toInstant()
                .minus(site.config().getAccessTokenRenewalWindow());
        if (clock.instant().isBefore(renewalStartsAt)) {
            return body;
        }

        UserverAccessToken renewed = tokenUtils.issueAccessToken(
                auth,
                site.config().getUserTokenSecret(),
                site.config().getAccessTokenValidity());
        iResponse.withAtt(List.of(ResponseAttachment.accessToken(renewed.getAccessToken())));
        response.getHeaders().setCacheControl("no-store");
        return body;
    }
}
