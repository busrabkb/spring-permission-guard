# Changelog

## 1.0.0

- Initial release
- `@RequiresPermission` annotation with `value`, `anyOf`, and `allOf` support
- `@ResourceAccess` annotation with pluggable `ResourceAuthorizationHandler` SPI
- Auto-configuration with no-op fallback when no `PermissionSource` bean is registered
- Spring Boot 3.x compatible (forward compatible with Spring Boot 4.x)
