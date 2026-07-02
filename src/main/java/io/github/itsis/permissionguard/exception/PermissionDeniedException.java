package io.github.itsis.permissionguard.exception;

import io.github.itsis.permissionguard.model.ResourceAction;

public class PermissionDeniedException extends RuntimeException {

    private final String permission;
    private final String resourceType;
    private final ResourceAction action;

    public PermissionDeniedException(String permission) {
        super("Access denied: missing permission '" + permission + "'");
        this.permission = permission;
        this.resourceType = null;
        this.action = null;
    }

    public PermissionDeniedException(String resourceType, ResourceAction action) {
        super("Access denied: " + action + " on " + resourceType);
        this.resourceType = resourceType;
        this.action = action;
        this.permission = null;
    }

    public PermissionDeniedException(String message, Throwable cause) {
        super(message, cause);
        this.permission = null;
        this.resourceType = null;
        this.action = null;
    }

    public String getPermission() {
        return permission;
    }

    public String getResourceType() {
        return resourceType;
    }

    public ResourceAction getAction() {
        return action;
    }
}
