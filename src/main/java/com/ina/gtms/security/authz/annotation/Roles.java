package com.ina.gtms.security.authz.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Roles {
    /**
     * One or more roles required (any match grants access), e.g. {"TMS_ADMIN", "MERCHANT"}
     */
    String[] value();
}

