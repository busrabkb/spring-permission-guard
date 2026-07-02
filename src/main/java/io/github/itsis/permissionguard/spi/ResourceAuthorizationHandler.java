package io.github.itsis.permissionguard.spi;

import io.github.itsis.permissionguard.model.ResourceAction;

public interface ResourceAuthorizationHandler {

    boolean supports(String resourceType, ResourceAction action);

    void authorize(
            String resourceType,
            ResourceAction action,
            Object resourceId,
            Object[] methodArgs);
}
