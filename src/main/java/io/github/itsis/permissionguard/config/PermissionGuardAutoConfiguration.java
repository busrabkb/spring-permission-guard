package io.github.itsis.permissionguard.config;

import io.github.itsis.permissionguard.aspect.PermissionGuardAspect;
import io.github.itsis.permissionguard.spi.PermissionSource;
import io.github.itsis.permissionguard.spi.ResourceAuthorizationHandler;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;

@AutoConfiguration
@EnableAspectJAutoProxy
public class PermissionGuardAutoConfiguration {

    private static final Logger log = LoggerFactory.getLogger(PermissionGuardAutoConfiguration.class);

    @Bean
    @ConditionalOnMissingBean
    public PermissionSource noOpPermissionSource() {
        log.warn(
                "[PermissionGuard] No PermissionSource bean found. "
                        + "All permission checks will be skipped. "
                        + "Implement PermissionSource for production use.");
        return NoOpPermissionSource.INSTANCE;
    }

    @Bean
    @ConditionalOnMissingBean
    public PermissionGuardAspect permissionGuardAspect(
            PermissionSource permissionSource, List<ResourceAuthorizationHandler> handlers) {
        return new PermissionGuardAspect(permissionSource, handlers);
    }
}
