package com.kovian.api.desktop;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.context.ConfigurableApplicationContext;

class DesktopMigrationShutdownRunnerTest {
    @Test
    void closesApplicationContextAfterOneShotMigrationStartup() throws Exception {
        ConfigurableApplicationContext context = org.mockito.Mockito.mock(ConfigurableApplicationContext.class);
        DesktopMigrationShutdownRunner runner = new DesktopMigrationShutdownRunner(context);

        runner.run(new DefaultApplicationArguments(new String[0]));

        verify(context).close();
    }
}