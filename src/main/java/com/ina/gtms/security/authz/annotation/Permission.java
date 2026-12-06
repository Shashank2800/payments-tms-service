package com.ina.gtms.security.authz.annotation;

import java.lang.annotation.*;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Permission {
    /**
     * Required permission, e.g. "DEVICE:VIEW", "DEVICE:READ", "DEVICE:DELETE", "DEVICE:CREATE"
     */
    String value();
}

