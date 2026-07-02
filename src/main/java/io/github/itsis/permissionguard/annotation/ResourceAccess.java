package io.github.itsis.permissionguard.annotation;

import io.github.itsis.permissionguard.model.ResourceAction;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ResourceAccess {

    ResourceAction action();

    String resourceType();

    String idParam() default "";
}
