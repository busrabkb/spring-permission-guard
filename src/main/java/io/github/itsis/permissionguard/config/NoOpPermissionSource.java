package io.github.itsis.permissionguard.config;

import io.github.itsis.permissionguard.spi.PermissionSource;
import java.util.Collections;
import java.util.Set;

final class NoOpPermissionSource implements PermissionSource {

    static final NoOpPermissionSource INSTANCE = new NoOpPermissionSource();

    private NoOpPermissionSource() {
    }

    @Override
    public Set<String> getCurrentUserPermissions() {
        return Collections.emptySet();
    }

    @Override
    public boolean isEnforced() {
        return false;
    }
}
