package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;

import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.core.MethodParameter;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class UserverAccessSiteValidator implements SmartInitializingSingleton {
    private final Set<String> siteNames;
    private final RequestMappingHandlerMapping handlerMapping;

    UserverAccessSiteValidator(
            List<Userver> sites,
            RequestMappingHandlerMapping handlerMapping) {
        this.siteNames = sites.stream().map(site -> site.web().name()).collect(Collectors.toUnmodifiableSet());
        this.handlerMapping = handlerMapping;
    }

    @Override
    public void afterSingletonsInstantiated() {
        handlerMapping.getHandlerMethods().values().forEach(handler -> {
            for (MethodParameter parameter : handler.getMethodParameters()) {
                UserverWebsiteUserAccessControl access = parameter.getParameterAnnotation(UserverWebsiteUserAccessControl.class);
                if (access != null && !siteNames.contains(access.site())) {
                    throw new IllegalStateException(
                            "Unknown userver site '" + access.site() + "' on " + handler.getShortLogMessage());
                }
            }
        });
    }
}
