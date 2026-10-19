package com.kovian.api.config;

import java.util.HashMap;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

/**
 * Automatically intercepts early environment initialization to normalize database URLs
 * provided by cloud platforms (Render, Heroku, Railway, Neon, Supabase) via {@code DATABASE_URL}
 * or {@code KOVIAN_DATABASE_URL} from {@code postgres://...} to standard {@code jdbc:postgresql://...}.
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class DatabaseEnvironmentPostProcessor implements EnvironmentPostProcessor {

    public static final String PROPERTY_SOURCE_NAME = "kovianDatabaseUrlOverrides";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String rawUrl = environment.getProperty("KOVIAN_DATABASE_URL");
        if (!StringUtils.hasText(rawUrl)) {
            rawUrl = environment.getProperty("DATABASE_URL");
        }
        if (!StringUtils.hasText(rawUrl)) {
            rawUrl = environment.getProperty("spring.datasource.url");
        }

        if (StringUtils.hasText(rawUrl) && (rawUrl.startsWith("postgres://") || rawUrl.startsWith("postgresql://"))) {
            String defaultUser = environment.getProperty("KOVIAN_DATABASE_USERNAME",
                environment.getProperty("DATABASE_USERNAME", environment.getProperty("spring.datasource.username", "kovian")));
            String defaultPass = environment.getProperty("KOVIAN_DATABASE_PASSWORD",
                environment.getProperty("DATABASE_PASSWORD", environment.getProperty("spring.datasource.password", "")));

            var normalized = DatabaseConnectionUrlNormalizer.normalize(rawUrl, defaultUser, defaultPass);

            Map<String, Object> overrides = new HashMap<>();
            overrides.put("spring.datasource.url", normalized.jdbcUrl());
            if (StringUtils.hasText(normalized.username())) {
                overrides.put("spring.datasource.username", normalized.username());
            }
            if (StringUtils.hasText(normalized.password())) {
                overrides.put("spring.datasource.password", normalized.password());
            }

            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE_NAME, overrides));
        }
    }
}
