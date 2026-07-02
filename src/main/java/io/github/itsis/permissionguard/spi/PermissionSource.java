package io.github.itsis.permissionguard.spi;

import java.util.Arrays;
import java.util.Set;

public interface PermissionSource {

    Set<String> getCurrentUserPermissions();

    default boolean hasPermission(String permission) {
        return getCurrentUserPermissions().contains(permission);
    }

    default boolean hasAnyPermission(String... permissions) {
        Set<String> owned = getCurrentUserPermissions();
        return Arrays.stream(permissions).anyMatch(owned::contains);
    }

    default boolean hasAllPermissions(String... permissions) {
        Set<String> owned = getCurrentUserPermissions();
        return Arrays.stream(permissions).allMatch(owned::contains);
    }

    default boolean isEnforced() {
        return true;
    }
}
