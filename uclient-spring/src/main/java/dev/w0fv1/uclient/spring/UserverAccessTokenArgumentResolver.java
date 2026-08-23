package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.authorizer.AccessAuth;
import dev.w0fv1.uclient.value.UserverRequestHeaders;
import dev.w0fv1.uclient.authorizer.AccessAuthorizer;
import dev.w0fv1.uclient.authorizer.AccessControlException;
import dev.w0fv1.uclient.authorizer.AccessTokenUtils;
import dev.w0fv1.uclient.value.eunm.Role;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.lang.annotation.Annotation;
import java.util.Objects;
import java.util.function.Function;

public final class UserverAccessTokenArgumentResolver<A extends Annotation>
        implements HandlerMethodArgumentResolver {
    private final Class<A> annotationType;
    private final Function<A, Role> roleResolver;
    private final Function<HttpServletRequest, String> secretResolver;
    private final Function<HttpServletRequest, String> audienceResolver;
    private final AccessTokenUtils tokenUtils = new AccessTokenUtils();
    private final AccessAuthorizer authorizer = new AccessAuthorizer();

    public UserverAccessTokenArgumentResolver(
            Class<A> annotationType,
            Function<A, Role> roleResolver,
            Function<HttpServletRequest, String> secretResolver,
            Function<HttpServletRequest, String> audienceResolver) {
        this.annotationType = Objects.requireNonNull(annotationType, "annotationType is required");
        this.roleResolver = Objects.requireNonNull(roleResolver, "roleResolver is required");
        this.secretResolver = Objects.requireNonNull(secretResolver, "secretResolver is required");
        this.audienceResolver = Objects.requireNonNull(audienceResolver, "audienceResolver is required");
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return AccessAuth.class.equals(parameter.getParameterType())
                && parameter.hasParameterAnnotation(annotationType);
    }

    @Override
    public AccessAuth resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        String token = webRequest.getHeader(UserverRequestHeaders.ACCESS_AUTHORIZATION);
        AccessAuth auth = AccessAuth.AnonymousAccessAuth();
        if (token != null && !token.isBlank()) {
            String secret = secretResolver.apply(request);
            if (secret == null || secret.isBlank()) {
                throw new AccessControlException(AccessAuthorizer.AuthResult.INVALID);
            }
            auth = tokenUtils.decodeAuthorizationHeader(token, audienceResolver.apply(request), secret);
        }
        auth.setDeviceId(webRequest.getHeader(UserverRequestHeaders.DEVICE_ID));

        A annotation = parameter.getParameterAnnotation(annotationType);
        AccessAuthorizer.AuthResult result = authorizer.authorize(auth, roleResolver.apply(annotation));
        if (result != AccessAuthorizer.AuthResult.PASS) {
            throw new AccessControlException(result);
        }
        return auth;
    }
}
