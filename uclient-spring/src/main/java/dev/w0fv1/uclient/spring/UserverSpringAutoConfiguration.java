package dev.w0fv1.uclient.spring;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cache.CacheManager;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.List;
import java.time.Clock;
import java.time.Duration;
import org.springframework.core.Ordered;

@AutoConfiguration
@ConditionalOnClass(WebMvcConfigurer.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class UserverSpringAutoConfiguration {
    @Bean
    public UserverSiteFactory userverSiteFactory(
            @Value("${userver.protocol:https}") String protocol,
            @Value("${userver.base-url}") String baseUrl,
            @Value("${userver.api-url:}") String apiUrl,
            @Value("${userver.apiw-url:}") String apiwUrl,
            @Value("${userver.admin-url:}") String adminUrl,
            @Value("${userver.login-path:/login}") String loginPath,
            @Value("${userver.access-token-validity:48h}") Duration accessTokenValidity,
            @Value("${userver.access-token-renewal-window:2h}") Duration accessTokenRenewalWindow,
            CacheManager cacheManager) {
        return new UserverSiteFactory(
                protocol,
                baseUrl,
                apiUrl,
                apiwUrl,
                adminUrl,
                loginPath,
                accessTokenValidity,
                accessTokenRenewalWindow,
                cacheManager);
    }

    @Bean
    public WebMvcConfigurer userverSiteWebMvcConfigurer(List<UserverSite> sites) {
        UserverSiteAccessTokenArgumentResolver resolver =
                new UserverSiteAccessTokenArgumentResolver(sites);
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(resolver);
            }
        };
    }

    @Bean
    public SmartInitializingSingleton userverAccessSiteValidator(
            List<UserverSite> sites,
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
        return new UserverAccessSiteValidator(sites, handlerMapping);
    }

    @Bean
    public UserverResponseAttachmentAdvice userverResponseAttachmentAdvice() {
        return new UserverResponseAttachmentAdvice(Clock.systemUTC());
    }

    @Bean
    public RouterFunction<ServerResponse> userverSiteRoutes(
            List<UserverSite> sites,
            List<UserverCallbackContributor> contributors) {
        return UserverSiteRoutes.create(sites, contributors);
    }

    @Bean
    public FilterRegistrationBean<UserverContentLogFilter> userverContentLogFilter(
            List<UserverSite> sites,
            @Value("${userver.content-log.enabled:true}") boolean enabled) {
        UserverSite mainSite = enabled
                ? sites.stream().filter(UserverSite::mainSite).findFirst().orElse(null)
                : null;
        FilterRegistrationBean<UserverContentLogFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new UserverContentLogFilter(mainSite));
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 30);
        return registration;
    }
}
