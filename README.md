# spring-permission-guard

Annotation-driven permission and resource access guard for Spring Boot applications.

Works with or without Spring Security. Register a `PermissionSource` bean to enable permission checks; without one, checks are skipped with a startup warning.

## Maven dependency

```xml
<dependency>
    <groupId>io.github.itsis</groupId>
    <artifactId>spring-permission-guard</artifactId>
    <version>1.0.0</version>
</dependency>
```

## PermissionSource implementation

```java
@Component
public class AppPermissionSource implements PermissionSource {

    private final SecurityContextService securityContextService;

    public AppPermissionSource(SecurityContextService securityContextService) {
        this.securityContextService = securityContextService;
    }

    @Override
    public Set<String> getCurrentUserPermissions() {
        return securityContextService.getCurrentUser()
                .getPermissions()
                .stream()
                .map(Enum::name)
                .collect(Collectors.toSet());
    }
}
```

## ResourceAuthorizationHandler implementation

```java
@Component
public class ProcessAuthorizationHandler implements ResourceAuthorizationHandler {

    @Override
    public boolean supports(String resourceType, ResourceAction action) {
        return "PROCESS".equals(resourceType);
    }

    @Override
    public void authorize(
            String resourceType,
            ResourceAction action,
            Object resourceId,
            Object[] args) {
        // load entity, resolve actor, verify access
        // throw new PermissionDeniedException("PROCESS", action) when denied
    }
}
```

## Usage examples

```java
@RequiresPermission("GM_NOTE_MANAGE")
public void createNote(...) { }

@RequiresPermission(anyOf = {"ADMIN_ACCESS", "GM_NOTE_MANAGE"})
public void readNote(...) { }

@RequiresPermission("PROCESS_ASSIGN")
@ResourceAccess(action = ResourceAction.ASSIGN, resourceType = "DEPARTMENT")
public void assignProcess(UUID processId, UUID departmentId) { }
```

## HTTP 403 mapping

Map `PermissionDeniedException` to HTTP 403 in your application:

```java
@ExceptionHandler(PermissionDeniedException.class)
@ResponseStatus(HttpStatus.FORBIDDEN)
public void handlePermissionDenied() {
}
```

## Requirements

- Java 21+
- Spring Boot 3.x (compatible with Spring Boot 4.x)
- Spring AOP enabled (auto-configured by this library)

## License

Apache License 2.0
