package io.github.itsis.permissionguard.aspect;

import io.github.itsis.permissionguard.annotation.RequiresPermission;
import io.github.itsis.permissionguard.annotation.ResourceAccess;
import io.github.itsis.permissionguard.exception.PermissionDeniedException;
import io.github.itsis.permissionguard.model.ResourceAction;
import io.github.itsis.permissionguard.spi.PermissionSource;
import io.github.itsis.permissionguard.spi.ResourceAuthorizationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.List;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

@Aspect
public class PermissionGuardAspect {

    private final PermissionSource permissionSource;
    private final List<ResourceAuthorizationHandler> handlers;

    public PermissionGuardAspect(
            PermissionSource permissionSource, List<ResourceAuthorizationHandler> handlers) {
        this.permissionSource = permissionSource;
        this.handlers = handlers == null ? List.of() : List.copyOf(handlers);
    }

    @Around("@annotation(io.github.itsis.permissionguard.annotation.RequiresPermission)"
            + " || @annotation(io.github.itsis.permissionguard.annotation.ResourceAccess)")
    public Object enforce(ProceedingJoinPoint joinPoint) throws Throwable {
        Method method = ((MethodSignature) joinPoint.getSignature()).getMethod();

        RequiresPermission requiresPermission = resolveRequiresPermission(method);
        if (requiresPermission != null) {
            checkPermission(requiresPermission);
        }

        ResourceAccess resourceAccess = method.getAnnotation(ResourceAccess.class);
        if (resourceAccess != null) {
            authorizeResource(resourceAccess, method, joinPoint.getArgs());
        }

        return joinPoint.proceed();
    }

    private RequiresPermission resolveRequiresPermission(Method method) {
        RequiresPermission annotation = method.getAnnotation(RequiresPermission.class);
        if (annotation != null) {
            return annotation;
        }
        return method.getDeclaringClass().getAnnotation(RequiresPermission.class);
    }

    private void checkPermission(RequiresPermission annotation) {
        if (!permissionSource.isEnforced()) {
            return;
        }

        String value = annotation.value();
        if (value != null && !value.isBlank()) {
            if (!permissionSource.hasPermission(value.trim())) {
                throw new PermissionDeniedException(value.trim());
            }
        }

        String[] anyOf = annotation.anyOf();
        if (anyOf != null && anyOf.length > 0) {
            if (!permissionSource.hasAnyPermission(anyOf)) {
                throw new PermissionDeniedException(anyOf[0]);
            }
        }

        String[] allOf = annotation.allOf();
        if (allOf != null && allOf.length > 0) {
            if (!permissionSource.hasAllPermissions(allOf)) {
                throw new PermissionDeniedException(allOf[0]);
            }
        }
    }

    private void authorizeResource(ResourceAccess annotation, Method method, Object[] args) {
        String resourceType = annotation.resourceType();
        ResourceAction action = annotation.action();
        Object resourceId = resolveResourceId(method, args, annotation.idParam());

        ResourceAuthorizationHandler handler = findHandler(resourceType, action);
        handler.authorize(resourceType, action, resourceId, args);
    }

    private ResourceAuthorizationHandler findHandler(String resourceType, ResourceAction action) {
        for (ResourceAuthorizationHandler handler : handlers) {
            if (handler.supports(resourceType, action)) {
                return handler;
            }
        }
        throw new PermissionDeniedException(resourceType, action);
    }

    private Object resolveResourceId(Method method, Object[] args, String idParam) {
        if (idParam != null && !idParam.isBlank()) {
            return findNamedParameter(method, args, idParam.trim());
        }
        return findFirstSupportedParameter(args);
    }

    private Object findNamedParameter(Method method, Object[] args, String paramName) {
        Parameter[] parameters = method.getParameters();
        for (int index = 0; index < parameters.length; index++) {
            if (paramName.equals(parameters[index].getName())) {
                return args[index];
            }
        }
        return null;
    }

    private Object findFirstSupportedParameter(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof UUID || arg instanceof Long) {
                return arg;
            }
        }
        return null;
    }
}
