package com.dev.quikkkk.core.config;

import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;

import java.util.List;

/**
 * Explicit production cache configuration.
 *
 * The production profile must always expose a CacheManager because several
 * services use Spring's cache abstraction. Redis remains optional: when it is
 * unavailable, these local caches keep application startup deterministic.
 */
@Configuration
@EnableCaching
@Profile("prod-no-redis")
public class ProductionCacheConfig {

    @Bean
    @ConditionalOnMissingBean(CacheManager.class)
    public CacheManager cacheManager() {
        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                new ConcurrentMapCache("users"),
                new ConcurrentMapCache("clientProfiles"),
                new ConcurrentMapCache("trainerProfiles"),
                new ConcurrentMapCache("commercialPlans"),
                new ConcurrentMapCache("dashboardMetrics"),
                new ConcurrentMapCache("analytics"),
                new ConcurrentMapCache("lists")
        ));
        manager.initializeCaches();
        return manager;
    }
}