package io.github.itsis.permissionguard.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.itsis.permissionguard.aspect.PermissionGuardAspect;
import io.github.itsis.permissionguard.spi.PermissionSource;
import io.github.itsis.permissionguard.spi.ResourceAuthorizationHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class PermissionGuardAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(PermissionGuardAutoConfiguration.class));

    private ListAppender<ILoggingEvent> logAppender;

    @AfterEach
    void tearDown() {
        if (logAppender != null) {
            Logger logger = (Logger) LoggerFactory.getLogger(PermissionGuardAutoConfiguration.class);
            logger.detachAppender(logAppender);
        }
    }

    @Test
    void registersNoOpPermissionSourceAndAspectWhenNoCustomBeansExist() {
        attachLogAppender();

        contextRunner.run(context -> {
            assertThat(context).hasSingleBean(PermissionSource.class);
            assertThat(context).hasSingleBean(PermissionGuardAspect.class);
            assertThat(context.getBean(PermissionSource.class)).isSameAs(NoOpPermissionSource.INSTANCE);
            assertThat(context.getBean(PermissionSource.class).isEnforced()).isFalse();
        });

        verifyWarnLogged();
    }

    @Test
    void usesCustomPermissionSourceWhenProvided() {
        PermissionSource customSource = mock(PermissionSource.class);

        contextRunner.withBean(PermissionSource.class, () -> customSource).run(context -> {
            assertThat(context.getBean(PermissionSource.class)).isSameAs(customSource);
            assertThat(context).hasSingleBean(PermissionGuardAspect.class);
        });
    }

    @Test
    void injectsResourceAuthorizationHandlersIntoAspect() {
        ResourceAuthorizationHandler handler = mock(ResourceAuthorizationHandler.class);

        contextRunner.withBean(ResourceAuthorizationHandler.class, () -> handler).run(context -> {
            PermissionGuardAspect aspect = context.getBean(PermissionGuardAspect.class);
            assertThat(aspect).isNotNull();
        });
    }

    private void attachLogAppender() {
        Logger logger = (Logger) LoggerFactory.getLogger(PermissionGuardAutoConfiguration.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
    }

    private void verifyWarnLogged() {
        assertThat(logAppender.list)
                .anyMatch(event -> event.getLevel().toString().equals("WARN")
                        && event.getFormattedMessage().contains("[PermissionGuard]")
                        && event.getFormattedMessage().contains("All permission checks will be skipped"));
    }
}
