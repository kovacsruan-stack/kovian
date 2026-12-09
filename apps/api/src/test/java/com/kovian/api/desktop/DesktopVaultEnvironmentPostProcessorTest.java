package com.kovian.api.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.io.support.SpringFactoriesLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import com.fasterxml.jackson.databind.ObjectMapper;

class DesktopVaultEnvironmentPostProcessorTest {

    @Test
    void registersEnvironmentPostProcessorsWithSpringBootFactoriesLoader() {
        var processorNames = SpringFactoriesLoader.loadFactoryNames(
            EnvironmentPostProcessor.class,
            getClass().getClassLoader()
        );

        assertTrue(processorNames.contains(DesktopVaultEnvironmentPostProcessor.class.getName()));
        assertTrue(processorNames.contains(com.kovian.api.config.DatabaseEnvironmentPostProcessor.class.getName()));
    }

    @Test
    void injectsDatasourcePasswordWhenDesktopProfileActiveAndSecretInVault(@TempDir Path tempDir) throws Exception {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        vault.storeSecret("DATABASE_PASSWORD", "SuperSecretPassword123!");
        vault.storeSecret("DATABASE_APP_PASSWORD", "RestrictedRuntimePassword123!");

        StandardEnvironment environment = new StandardEnvironment();
        environment.addActiveProfile("desktop");
        System.setProperty("kovian.desktop.vault.directory", tempDir.toString());

        try {
            DesktopVaultEnvironmentPostProcessor processor = new DesktopVaultEnvironmentPostProcessor();
            processor.postProcessEnvironment(environment, new SpringApplication());

            assertEquals("RestrictedRuntimePassword123!", environment.getProperty("spring.datasource.password"));
            assertEquals("SuperSecretPassword123!", environment.getProperty("spring.flyway.password"));
            assertEquals("SuperSecretPassword123!", environment.getProperty("KOVIAN_DATABASE_PASSWORD"));
            assertEquals("RestrictedRuntimePassword123!", environment.getProperty("KOVIAN_DATABASE_APP_PASSWORD"));
        } finally {
            System.clearProperty("kovian.desktop.vault.directory");
        }
    }

    @Test
    void doesNotOverrideWhenDatabasePasswordExplicitlyConfigured(@TempDir Path tempDir) throws Exception {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        vault.storeSecret("DATABASE_PASSWORD", "VaultPassword");
        vault.storeSecret("DATABASE_APP_PASSWORD", "VaultRuntimePassword123!");

        StandardEnvironment environment = new StandardEnvironment();
        environment.addActiveProfile("desktop");
        environment.getPropertySources().addFirst(
            new MapPropertySource("explicitEnv", Map.of("KOVIAN_DATABASE_PASSWORD", "ExplicitEnvPassword"))
        );
        System.setProperty("kovian.desktop.vault.directory", tempDir.toString());

        try {
            DesktopVaultEnvironmentPostProcessor processor = new DesktopVaultEnvironmentPostProcessor();
            processor.postProcessEnvironment(environment, new SpringApplication());

            assertEquals("ExplicitEnvPassword", environment.getProperty("KOVIAN_DATABASE_PASSWORD"));
            assertEquals("VaultRuntimePassword123!", environment.getProperty("spring.datasource.password"));
            assertEquals("ExplicitEnvPassword", environment.getProperty("spring.flyway.password"));
        } finally {
            System.clearProperty("kovian.desktop.vault.directory");
        }
    }
    @Test
    void neverFallsBackToMigratorPasswordForRuntimeDatasource(@TempDir Path tempDir) throws Exception {
        WindowsDpapiCredentialVault vault = new WindowsDpapiCredentialVault(tempDir.toString(), new ObjectMapper());
        vault.storeSecret("DATABASE_PASSWORD", "OnlyMigratorPassword123!");

        StandardEnvironment environment = new StandardEnvironment();
        environment.addActiveProfile("desktop");
        System.setProperty("kovian.desktop.vault.directory", tempDir.toString());

        try {
            DesktopVaultEnvironmentPostProcessor processor = new DesktopVaultEnvironmentPostProcessor();
            processor.postProcessEnvironment(environment, new SpringApplication());

            assertNull(environment.getProperty("spring.datasource.password"));
            assertEquals("OnlyMigratorPassword123!", environment.getProperty("spring.flyway.password"));
        } finally {
            System.clearProperty("kovian.desktop.vault.directory");
        }
    }
    @Test
    void ignoresNonDesktopProfiles(@TempDir Path tempDir) {
        StandardEnvironment environment = new StandardEnvironment();
        environment.addActiveProfile("cloud");

        DesktopVaultEnvironmentPostProcessor processor = new DesktopVaultEnvironmentPostProcessor();
        processor.postProcessEnvironment(environment, new SpringApplication());

        assertNull(environment.getProperty("spring.datasource.password"));
    }
}
