package com.company.platform.logging.boot2;

import com.company.platform.logging.AccessLogger;
import com.company.platform.logging.RequestIdGenerator;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.DispatcherType;
import javax.servlet.http.HttpServletRequest;
import java.util.EnumSet;

@Configuration(proxyBeanMethods = false)
@AutoConfigureAfter(UnifiedLoggingAutoConfiguration.class)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({OncePerRequestFilter.class, HttpServletRequest.class})
@ConditionalOnBean(AccessLogger.class)
@ConditionalOnProperty(prefix = "company.logging.access", name = "enabled", havingValue = "true", matchIfMissing = true)
public class UnifiedLoggingHttpAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean(name = "unifiedAccessLogFilterRegistration")
    public FilterRegistrationBean<UnifiedAccessLogFilter> unifiedAccessLogFilterRegistration(
        AccessLogger accessLogger, RequestIdGenerator requestIdGenerator, Boot2UnifiedLoggingProperties properties) {
        UnifiedAccessLogFilter filter = new UnifiedAccessLogFilter(accessLogger, requestIdGenerator, properties.getAccess());
        FilterRegistrationBean<UnifiedAccessLogFilter> registration = new FilterRegistrationBean<UnifiedAccessLogFilter>();
        registration.setName("unifiedAccessLogFilter");
        registration.setFilter(filter);
        registration.setOrder(properties.getAccess().getFilterOrder());
        registration.setAsyncSupported(true);
        registration.setDispatcherTypes(EnumSet.of(DispatcherType.REQUEST, DispatcherType.ASYNC));
        registration.addUrlPatterns("/*");
        return registration;
    }
}
