package com.ina.gtms.security.authz.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AccessControl {
    /**
     * Required role (single)
     */
    String role() default "";

    /**
     * Required roles (any of these)
     */
    String[] roles() default {};

    /**
     * Required permission (single)
     */
    String permission() default "";

    /**
     * Required permissions (all of these)
     */
    String[] permissions() default {};
}

