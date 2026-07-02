package io.github.itsis.permissionguard.aspect;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.itsis.permissionguard.annotation.RequiresPermission;
import io.github.itsis.permissionguard.annotation.ResourceAccess;
import io.github.itsis.permissionguard.exception.PermissionDeniedException;
import io.github.itsis.permissionguard.model.ResourceAction;
import io.github.itsis.permissionguard.spi.PermissionSource;
import io.github.itsis.permissionguard.spi.ResourceAuthorizationHandler;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionGuardAspectTest {

    @Mock
    private PermissionSource permissionSource;

    @Mock
    private ResourceAuthorizationHandler resourceHandler;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    private PermissionGuardAspect aspect;

    @BeforeEach
    void setUp() {
        aspect = new PermissionGuardAspect(permissionSource, List.of(resourceHandler));
        when(permissionSource.isEnforced()).thenReturn(true);
    }

    @Test
    void allowsWhenPermissionIsPresent() throws Throwable {
        stubMethod("permissionOnly");
        when(permissionSource.hasPermission("PROCESS_CREATE")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn("ok");

        assertDoesNotThrow(() -> aspect.enforce(joinPoint));
        verify(joinPoint).proceed();
    }

    @Test
    void deniesWhenPermissionIsMissing() throws Throwable {
        stubMethod("permissionOnly");
        when(permissionSource.hasPermission("PROCESS_CREATE")).thenReturn(false);

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(joinPoint, never()).proceed();
    }

    @Test
    void allowsWhenAnyOfPermissionMatches() throws Throwable {
        stubMethod("anyOfPermission");
        when(permissionSource.hasAnyPermission("GM_NOTE_MANAGE", "CACHE_MANAGE")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn("ok");

        assertDoesNotThrow(() -> aspect.enforce(joinPoint));
        verify(joinPoint).proceed();
    }

    @Test
    void deniesWhenAnyOfPermissionMissing() throws Throwable {
        stubMethod("anyOfPermission");
        when(permissionSource.hasAnyPermission("GM_NOTE_MANAGE", "CACHE_MANAGE")).thenReturn(false);

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(joinPoint, never()).proceed();
    }

    @Test
    void allowsWhenAllOfPermissionsPresent() throws Throwable {
        stubMethod("allOfPermission");
        when(permissionSource.hasAllPermissions("PROCESS_VIEW", "PROCESS_ASSIGN")).thenReturn(true);
        when(joinPoint.proceed()).thenReturn("ok");

        assertDoesNotThrow(() -> aspect.enforce(joinPoint));
        verify(joinPoint).proceed();
    }

    @Test
    void deniesWhenAllOfPermissionMissing() throws Throwable {
        stubMethod("allOfPermission");
        when(permissionSource.hasAllPermissions("PROCESS_VIEW", "PROCESS_ASSIGN")).thenReturn(false);

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(joinPoint, never()).proceed();
    }

    @Test
    void deniesWhenResourceHandlerRejectsAccess() throws Throwable {
        UUID processId = UUID.randomUUID();
        stubMethod("resourceOnly", new Class<?>[] {UUID.class}, new Object[] {processId});
        when(resourceHandler.supports("PROCESS", ResourceAction.DELETE)).thenReturn(true);
        doThrow(new PermissionDeniedException("PROCESS", ResourceAction.DELETE))
                .when(resourceHandler)
                .authorize(eq("PROCESS"), eq(ResourceAction.DELETE), eq(processId), any());

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(joinPoint, never()).proceed();
    }

    @Test
    void deniesWhenResourceHandlerNotFound() throws Throwable {
        UUID processId = UUID.randomUUID();
        stubMethod("resourceOnly", new Class<?>[] {UUID.class}, new Object[] {processId});
        when(resourceHandler.supports("PROCESS", ResourceAction.DELETE)).thenReturn(false);

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(joinPoint, never()).proceed();
    }

    @Test
    void checksPermissionBeforeResourceAccess() throws Throwable {
        UUID processId = UUID.randomUUID();
        stubMethod("combined", new Class<?>[] {UUID.class}, new Object[] {processId});
        when(permissionSource.hasPermission("PROCESS_ASSIGN")).thenReturn(true);
        when(resourceHandler.supports("DEPARTMENT", ResourceAction.ASSIGN)).thenReturn(true);
        when(joinPoint.proceed()).thenReturn("ok");

        assertDoesNotThrow(() -> aspect.enforce(joinPoint));

        InOrder order = inOrder(permissionSource, resourceHandler, joinPoint);
        order.verify(permissionSource).hasPermission("PROCESS_ASSIGN");
        order.verify(resourceHandler).authorize(eq("DEPARTMENT"), eq(ResourceAction.ASSIGN), eq(processId), any());
        order.verify(joinPoint).proceed();
    }

    @Test
    void skipsResourceAccessWhenPermissionFails() throws Throwable {
        UUID processId = UUID.randomUUID();
        stubMethod("combined", new Class<?>[] {UUID.class}, new Object[] {processId});
        when(permissionSource.hasPermission("PROCESS_ASSIGN")).thenReturn(false);

        assertThrows(PermissionDeniedException.class, () -> aspect.enforce(joinPoint));
        verify(resourceHandler, never()).authorize(any(), any(), any(), any());
    }

    @Test
    void allowsWhenNoOpPermissionSourceIsUsed() throws Throwable {
        PermissionSource noOpSource = new PermissionSource() {
            @Override
            public Set<String> getCurrentUserPermissions() {
                return Set.of();
            }

            @Override
            public boolean isEnforced() {
                return false;
            }
        };
        PermissionGuardAspect noOpAspect = new PermissionGuardAspect(noOpSource, List.of(resourceHandler));
        stubMethod("permissionOnly");
        when(joinPoint.proceed()).thenReturn("ok");

        assertDoesNotThrow(() -> noOpAspect.enforce(joinPoint));
        verify(permissionSource, never()).hasPermission(any());
        verify(joinPoint).proceed();
    }

    private void stubMethod(String methodName) throws NoSuchMethodException {
        stubMethod(methodName, new Class<?>[0], new Object[0]);
    }

    private void stubMethod(String methodName, Class<?>[] parameterTypes, Object[] args)
            throws NoSuchMethodException {
        var method = GuardedService.class.getMethod(methodName, parameterTypes);
        when(joinPoint.getSignature()).thenReturn(methodSignature);
        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(args);
    }

    static class GuardedService {

        @RequiresPermission("PROCESS_CREATE")
        public void permissionOnly() {
        }

        @RequiresPermission(anyOf = {"GM_NOTE_MANAGE", "CACHE_MANAGE"})
        public void anyOfPermission() {
        }

        @RequiresPermission(allOf = {"PROCESS_VIEW", "PROCESS_ASSIGN"})
        public void allOfPermission() {
        }

        @ResourceAccess(action = ResourceAction.DELETE, resourceType = "PROCESS")
        public void resourceOnly(UUID processId) {
        }

        @RequiresPermission("PROCESS_ASSIGN")
        @ResourceAccess(action = ResourceAction.ASSIGN, resourceType = "DEPARTMENT")
        public void combined(UUID processId) {
        }
    }
}
