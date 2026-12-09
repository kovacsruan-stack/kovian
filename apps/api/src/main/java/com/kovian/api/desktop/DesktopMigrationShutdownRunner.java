package com.kovian.api.desktop;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The desktop-migrate profile is a one-shot operator command. Flyway runs during
 * context initialization; after the API context is ready, this runner closes it
 * so the migration process exits instead of leaving a server running.
 */
@Component
@Profile("desktop-migrate")
@Order(Ordered.LOWEST_PRECEDENCE)
public class DesktopMigrationShutdownRunner implements ApplicationRunner {
    private final ConfigurableApplicationContext applicationContext;

    public DesktopMigrationShutdownRunner(ConfigurableApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @Override
    public void run(ApplicationArguments args) {
        applicationContext.close();
    }
}