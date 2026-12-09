package com.kovian.api.desktop;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;
import org.springframework.util.StringUtils;

/**
 * Resolves separate runtime and migration credentials before DataSource/Flyway initialization.
 * Runtime connections use the unprivileged kovian_app role; Flyway retains the dedicated
 * local bootstrap/migrator credential. Both secrets are DPAPI protected at rest.
 */
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class DesktopVaultEnvironmentPostProcessor implements EnvironmentPostProcessor {
    private static final Logger log = LoggerFactory.getLogger(DesktopVaultEnvironmentPostProcessor.class);
    public static final String PROPERTY_SOURCE_NAME = "kovianDesktopVaultProperties";
    public static final String SLOT_DATABASE_PASSWORD = "DATABASE_PASSWORD";
    public static final String SLOT_DATABASE_APP_PASSWORD = "DATABASE_APP_PASSWORD";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!isDesktopProfileActive(environment)) return;

        String migrationPassword = environment.getProperty("KOVIAN_DATABASE_PASSWORD");
        String runtimePassword = environment.getProperty("KOVIAN_DATABASE_APP_PASSWORD");

        try {
            String customVaultDir = environment.getProperty("kovian.desktop.vault.directory");
            WindowsDpapiCredentialVault vault = StringUtils.hasText(customVaultDir)
                ? new WindowsDpapiCredentialVault(customVaultDir.trim(), new ObjectMapper())
                : new WindowsDpapiCredentialVault();

            if (!StringUtils.hasText(migrationPassword)) {
                migrationPassword = vault.resolveDatabasePasswordFile()
                    .or(() -> vault.resolveSecret(SLOT_DATABASE_PASSWORD))
                    .orElse("");
            }
            if (!StringUtils.hasText(runtimePassword)) {
                runtimePassword = vault.resolveDatabaseAppPasswordFile()
                    .or(() -> vault.resolveSecret(SLOT_DATABASE_APP_PASSWORD))
                    .orElse("");
            }

            Map<String, Object> properties = new HashMap<>();
            if (StringUtils.hasText(migrationPassword)) {
                properties.put("spring.flyway.password", migrationPassword);
                properties.put("KOVIAN_DATABASE_PASSWORD", migrationPassword);
            }
            if (StringUtils.hasText(runtimePassword)) {
                properties.put("spring.datasource.password", runtimePassword);
                properties.put("KOVIAN_DATABASE_APP_PASSWORD", runtimePassword);
            }

            if (!properties.isEmpty()) {
                environment.getPropertySources().addFirst(
                    new MapPropertySource(PROPERTY_SOURCE_NAME, properties)
                );
            }

            if (!StringUtils.hasText(runtimePassword)) {
                log.error("[KOVIAN-VAULT] Restricted DATABASE_APP_PASSWORD is unavailable; runtime DataSource must fail closed.");
            }
            if (!StringUtils.hasText(migrationPassword)) {
                log.error("[KOVIAN-VAULT] DATABASE_PASSWORD migrator credential is unavailable; Flyway must fail closed.");
            }
            if (StringUtils.hasText(runtimePassword) && StringUtils.hasText(migrationPassword)) {
                log.info("[KOVIAN-VAULT] Separate runtime and Flyway database credentials resolved from protected vault.");
            }
        } catch (Exception ex) {
            log.error("[KOVIAN-VAULT] Failed to resolve database credentials during environment post-processing: {}",
                ex.getMessage());
        }
    }

    private boolean isDesktopProfileActive(ConfigurableEnvironment environment) {
        if (environment == null) return false;
        String profiles = environment.getProperty("spring.profiles.active");
        if (StringUtils.hasText(profiles)) {
            for (String p : profiles.split(",")) {
                if ("desktop".equalsIgnoreCase(p.trim())) return true;
            }
        }
        String springProfilesEnv = environment.getProperty("SPRING_PROFILES_ACTIVE");
        if (StringUtils.hasText(springProfilesEnv)) {
            for (String p : springProfilesEnv.split(",")) {
                if ("desktop".equalsIgnoreCase(p.trim())) return true;
            }
        }
        return environment.acceptsProfiles(Profiles.of("desktop"))
            || "true".equalsIgnoreCase(environment.getProperty("kovian.desktop.vault.enabled"))
            || "true".equalsIgnoreCase(environment.getProperty("KOVIAN_DESKTOP_VAULT_ENABLED"))
            || "desktop-local".equalsIgnoreCase(environment.getProperty("KOVIAN_DESKTOP_MODE"));
    }
}