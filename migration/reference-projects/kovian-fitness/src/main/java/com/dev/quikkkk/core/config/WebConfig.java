package com.dev.quikkkk.core.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import com.dev.quikkkk.core.utils.RateLimitInterceptor;

import com.dev.quikkkk.core.observability.HttpMetricsInterceptor;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final ObjectProvider<RateLimitInterceptor> rateLimitInterceptor;
    private final ObjectProvider<HttpMetricsInterceptor> httpMetricsInterceptor;

    public WebConfig(ObjectProvider<RateLimitInterceptor> rateLimitInterceptor, ObjectProvider<HttpMetricsInterceptor> httpMetricsInterceptor) {
        this.rateLimitInterceptor = rateLimitInterceptor;
        this.httpMetricsInterceptor = httpMetricsInterceptor;
    }
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        RateLimitInterceptor limiter = rateLimitInterceptor.getIfAvailable();
        if (limiter != null) registry.addInterceptor(limiter).addPathPatterns("/api/**");
        HttpMetricsInterceptor metrics = httpMetricsInterceptor.getIfAvailable();
        if (metrics != null) registry.addInterceptor(metrics).addPathPatterns("/api/**");
    }


}
