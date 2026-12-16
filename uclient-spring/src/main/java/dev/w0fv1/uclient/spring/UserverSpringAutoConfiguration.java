package dev.w0fv1.uclient.spring;

import dev.w0fv1.uclient.Userver;
import dev.w0fv1.uclient.UserverWeb;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.core.Ordered;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@AutoConfiguration
@ConditionalOnClass(WebMvcConfigurer.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
public class UserverSpringAutoConfiguration {
    @Bean
    public UserverFactory userverFactory(
            @Value("${userver.protocol:https}") String protocol,
            @Value("${userver.base-url}") String baseUrl,
            @Value("${userver.api-url:}") String apiUrl,
            @Value("${userver.apiw-url:}") String apiwUrl,
            @Value("${userver.admin-url:}") String adminUrl,
            @Value("${userver.login-path:/login}") String loginPath,
            @Value("${userver.access-token-validity:48h}") Duration accessTokenValidity,
            @Value("${userver.access-token-renewal-window:2h}") Duration accessTokenRenewalWindow,
            CacheManager cacheManager) {
        return new UserverFactory(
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

    record SiteClientRegistry(List<Userver> clients) {}

    @Bean
    SiteClientRegistry userverWebSites(List<Userver> clients) {
        return new SiteClientRegistry(clients.stream().filter(UserverWeb.class::isInstance).toList());
    }

    @Bean
    public WebMvcConfigurer userverSiteWebMvcConfigurer(SiteClientRegistry sites) {
        UserverSiteAccessTokenArgumentResolver resolver =
                new UserverSiteAccessTokenArgumentResolver(sites.clients());
        return new WebMvcConfigurer() {
            @Override
            public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
                resolvers.add(resolver);
            }
        };
    }

    @Bean
    public SmartInitializingSingleton userverAccessSiteValidator(
            SiteClientRegistry sites,
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping) {
        return new UserverAccessSiteValidator(sites.clients(), handlerMapping);
    }

    @Bean
    public UserverResponseAttachmentAdvice userverResponseAttachmentAdvice() {
        return new UserverResponseAttachmentAdvice(Clock.systemUTC());
    }

    @Bean(destroyMethod = "close")
    SiteDelivery userverSiteDelivery(SiteClientRegistry sites, List<UserverCallbackContributor> contributors) {
        return new SiteDelivery(sites.clients(), UserverSiteRouteRegistry.callbacksBySite(sites.clients(), contributors));
    }

    @Bean
    public RouterFunction<ServerResponse> userverSiteRoutes(SiteDelivery delivery) {
        return UserverSiteRouteRegistry.createRoutes(delivery.sites(), delivery.callbacks());
    }

    @Bean
    org.springframework.context.ApplicationListener<org.springframework.boot.context.event.ApplicationReadyEvent>
            userverPushStartup(SiteDelivery delivery) {
        return event -> delivery.start();
    }

    @Bean
    public FilterRegistrationBean<UserverContentLogFilter> userverContentLogFilter(
            @Qualifier("userverContentLog") ObjectProvider<Userver> site,
            @Value("${userver.content-log.enabled:true}") boolean enabled) {
        FilterRegistrationBean<UserverContentLogFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new UserverContentLogFilter(enabled ? site.getIfAvailable() : null));
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 30);
        return registration;
    }
}
