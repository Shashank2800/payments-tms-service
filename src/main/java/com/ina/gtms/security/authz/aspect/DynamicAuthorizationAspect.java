package com.ina.gtms.security.authz.aspect;

import com.ina.gtms.security.authz.annotation.AccessControl;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.security.authz.annotation.Roles;
import com.ina.gtms.security.authz.service.DynamicAuthorizationService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.annotation.Order;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

import java.util.*;

@Aspect
@Component
@Order(1)
@Slf4j
public class DynamicAuthorizationAspect {

    private final DynamicAuthorizationService dynamicAuthorizationService;

    @Autowired
    public DynamicAuthorizationAspect(DynamicAuthorizationService dynamicAuthorizationService) {
        this.dynamicAuthorizationService = dynamicAuthorizationService;
    }

    @Around("@annotation(permissionAnnotation)")
    public Object checkPermission(ProceedingJoinPoint joinPoint, Permission permissionAnnotation) throws Throwable {
        String requiredPermission = permissionAnnotation.value();
        log.debug("Evaluating @Permission('{}') on method: {}", requiredPermission, joinPoint.getSignature().toShortString());

        if (!dynamicAuthorizationService.hasPermission(requiredPermission)) {
            log.warn("Access denied for method  {}: Missing required permission '{}'",
                    joinPoint.getSignature().toShortString(), requiredPermission);
            throw new AccessDeniedException("Access Denied: Missing required permission '" + requiredPermission + "'");
        }

        return joinPoint.proceed();
    }

    @Around("@annotation(rolesAnnotation)")
    public Object checkRoles(ProceedingJoinPoint joinPoint, Roles rolesAnnotation) throws Throwable {
        String[] allowedRoles = rolesAnnotation.value();
        log.debug("Evaluating @Roles({}) on method: {}", Arrays.toString(allowedRoles), joinPoint.getSignature().toShortString());

        if (!dynamicAuthorizationService.hasAnyRole(Arrays.asList(allowedRoles))) {
            log.warn("Access denied for method{}: Missing required roles {}",
                    joinPoint.getSignature().toShortString(), Arrays.toString(allowedRoles));
            throw new AccessDeniedException("Access Denied: Missing required role");
        }

        return joinPoint.proceed();
    }

    @Around("@annotation(accessControl)")
    public Object checkAccessControl(ProceedingJoinPoint joinPoint, AccessControl accessControl) throws Throwable {
        log.debug("Evaluating @AccessControl on method: {}", joinPoint.getSignature().toShortString());

        // 1. Roles check
        Set<String> requiredRoles = new HashSet<>();
        if (accessControl.role() != null && !accessControl.role().trim().isEmpty()) {
            requiredRoles.add(accessControl.role().trim());
        }
        if (accessControl.roles() != null) {
            for (String r : accessControl.roles()) {
                if (r != null && !r.trim().isEmpty()) {
                    requiredRoles.add(r.trim());
                }
            }
        }
        if (!requiredRoles.isEmpty() && !dynamicAuthorizationService.hasAnyRole(requiredRoles)) {
            log.warn("Access denied for method {}: Missing required roles {}",
                    joinPoint.getSignature().toShortString(), requiredRoles);
            throw new AccessDeniedException("Access Denied: Missing required role");
        }

        // 2. Permissions check
        Set<String> requiredPermissions = new HashSet<>();
        if (accessControl.permission() != null && !accessControl.permission().trim().isEmpty()) {
            requiredPermissions.add(accessControl.permission().trim());
        }
        if (accessControl.permissions() != null) {
            for (String p : accessControl.permissions()) {
                if (p != null && !p.trim().isEmpty()) {
                    requiredPermissions.add(p.trim());
                }
            }
        }
        for (String perm : requiredPermissions) {
            if (!dynamicAuthorizationService.hasPermission(perm)) {
                log.warn("Access denied for method {}: Missing required permission '{}'",
                        joinPoint.getSignature().toShortString(), perm);
                throw new AccessDeniedException("Access Denied: Missing required permission '" + perm + "'");
            }
        }

        return joinPoint.proceed();
    }
}

