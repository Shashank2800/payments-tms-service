package com.ina.gtms.security.authz;

import com.ina.gtms.security.authz.annotation.AccessControl;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.security.authz.annotation.Roles;
import com.ina.gtms.security.authz.aspect.DynamicAuthorizationAspect;
import com.ina.gtms.security.authz.model.UserAuthzData;
import com.ina.gtms.security.authz.service.DynamicAuthorizationService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.reactive.function.client.WebClient;

import java.lang.annotation.Annotation;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DynamicAuthorizationAspectTest {

    @Mock
    private RedisTemplate<String, UserAuthzData> userAuthzRedisTemplate;

    @Mock
    private ValueOperations<String, UserAuthzData> valueOperations;

    @Mock
    private WebClient.Builder webClientBuilder;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private Signature signature;

    @Mock
    private SecurityContext securityContext;

    @Mock
    private Authentication authentication;

    @Mock
    private Jwt jwt;

    private DynamicAuthorizationService dynamicAuthorizationService;
    private DynamicAuthorizationAspect dynamicAuthorizationAspect;

    @BeforeEach
    void setUp() {
        lenient().when(userAuthzRedisTemplate.opsForValue()).thenReturn(valueOperations);
        dynamicAuthorizationService = new DynamicAuthorizationService(userAuthzRedisTemplate, webClientBuilder);
        dynamicAuthorizationAspect = new DynamicAuthorizationAspect(dynamicAuthorizationService);

        lenient().when(joinPoint.getSignature()).thenReturn(signature);
        lenient().when(signature.toShortString()).thenReturn("TestController.testMethod()");

        SecurityContextHolder.setContext(securityContext);
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.isAuthenticated()).thenReturn(true);
        lenient().when(authentication.getPrincipal()).thenReturn(jwt);
        lenient().when(jwt.getSubject()).thenReturn("user-abc-123");
    }

    private Permission mockPermission(String value) {
        return new Permission() {
            @Override
            public Class<? extends Annotation> annotationType() { return Permission.class; }
            @Override
            public String value() { return value; }
        };
    }

    private Roles mockRoles(String... roles) {
        return new Roles() {
            @Override
            public Class<? extends Annotation> annotationType() { return Roles.class; }
            @Override
            public String[] value() { return roles; }
        };
    }

    private AccessControl mockAccessControl(String role, String permission) {
        return new AccessControl() {
            @Override
            public Class<? extends Annotation> annotationType() { return AccessControl.class; }
            @Override
            public String role() { return role; }
            @Override
            public String[] roles() { return new String[0]; }
            @Override
            public String permission() { return permission; }
            @Override
            public String[] permissions() { return new String[0]; }
        };
    }

    @Test
    @DisplayName("SCENARIO 1: Admin removes DEVICE:DELETE -> user with existing token gets 403 AccessDenied")
    void scenario1_permissionRemoved_accessDenied() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("TMS_ADMIN"))
                .permissions(new HashSet<>(Set.of("DEVICE:VIEW", "DEVICE:READ", "DEVICE:CREATE"))) // NO DEVICE:DELETE
                .authzVersion(2L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);

        Permission permission = mockPermission("DEVICE:DELETE");

        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkPermission(joinPoint, permission)
        );
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 2: Admin adds DEVICE:CREATE -> user with existing token gains access immediately")
    void scenario2_permissionAdded_accessGranted() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("TMS_ADMIN"))
                .permissions(new HashSet<>(Set.of("DEVICE:CREATE", "DEVICE:VIEW")))
                .authzVersion(3L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);
        when(joinPoint.proceed()).thenReturn("SUCCESS");

        Permission permission = mockPermission("DEVICE:CREATE");
        Object result = dynamicAuthorizationAspect.checkPermission(joinPoint, permission);

        assertEquals("SUCCESS", result);
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    @DisplayName("SCENARIO 3: Admin removes TMS_ADMIN -> user calling admin endpoint gets 403 AccessDenied")
    void scenario3_roleRemoved_accessDenied() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("MERCHANT")) // TMS_ADMIN removed!
                .permissions(new HashSet<>(Set.of("DEVICE:VIEW")))
                .authzVersion(4L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);

        AccessControl accessControl = mockAccessControl("TMS_ADMIN", "DEVICE:DELETE");

        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkAccessControl(joinPoint, accessControl)
        );
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 4: Admin adds a new role -> user calling API requiring new role gains access")
    void scenario4_roleAdded_accessGranted() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("TMS_ADMIN", "SUPPORT_SPECIALIST"))
                .permissions(new HashSet<>())
                .authzVersion(5L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);
        when(joinPoint.proceed()).thenReturn("SUCCESS");

        Roles rolesAnnotation = mockRoles("SUPPORT_SPECIALIST");
        Object result = dynamicAuthorizationAspect.checkRoles(joinPoint, rolesAnnotation);

        assertEquals("SUCCESS", result);
        verify(joinPoint, times(1)).proceed();
    }

    @Test
    @DisplayName("SCENARIO 5: Admin deactivates User A -> existing token immediately denied access")
    void scenario5_userDeactivated_accessDenied() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(false) // DEACTIVATED!
                .roles(List.of("TMS_ADMIN"))
                .permissions(new HashSet<>(Set.of("DEVICE:VIEW", "DEVICE:CREATE", "DEVICE:DELETE")))
                .authzVersion(6L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);

        Permission permission = mockPermission("DEVICE:VIEW");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkPermission(joinPoint, permission)
        );
        assertTrue(ex.getMessage().contains("deactivated"));
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 9: Admin removes User A role in middle -> denied with 'User not registered in role mapping'")
    void scenario9_userRoleRemoved_throwsNotRegisteredInRoleMapping() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .registeredInRoleMapping(false)
                .roles(List.of())
                .permissions(Collections.emptySet())
                .authzVersion(7L)
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);

        Permission permission = mockPermission("DEVICE:VIEW");

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkPermission(joinPoint, permission)
        );
        assertEquals("User not registered in role mapping", ex.getMessage());
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 8: Redis unavailable -> safe fail closed without granting unverified access")
    void scenario8_redisUnavailable_failsClosed() throws Throwable {
        // Simulate Redis throwing connection exception
        when(valueOperations.get(anyString())).thenThrow(new RuntimeException("Redis connection refused"));

        // Authoritative call also fails or throws
        Permission permission = mockPermission("DEVICE:CREATE");

        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkPermission(joinPoint, permission)
        );
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 11: Unauthenticated request -> AccessDeniedException")
    void scenario11_unauthenticatedRequest_denied() {
        when(authentication.isAuthenticated()).thenReturn(false);

        Permission permission = mockPermission("DEVICE:VIEW");

        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkPermission(joinPoint, permission)
        );
    }

    @Test
    @DisplayName("SCENARIO 12: @Roles missing required role throws AccessDeniedException")
    void scenario12_rolesDenied() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("MERCHANT"))
                .permissions(Set.of("DEVICE:VIEW"))
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);

        Roles rolesAnnotation = mockRoles("TMS_ADMIN");
        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkRoles(joinPoint, rolesAnnotation));
        verify(joinPoint, never()).proceed();
    }

    @Test
    @DisplayName("SCENARIO 13: @AccessControl with roles[] and permissions[] grants and denies accurately")
    void scenario13_accessControlArraysAndPermissions() throws Throwable {
        UserAuthzData cachedData = UserAuthzData.builder()
                .userId("user-abc-123")
                .active(true)
                .roles(List.of("TMS_ADMIN"))
                .permissions(Set.of("DEVICE:VIEW", "STORE:CREATE"))
                .build();
        when(valueOperations.get("tms:authz:user:user-abc-123")).thenReturn(cachedData);
        when(joinPoint.proceed()).thenReturn("ALLOWED");

        AccessControl allowedControl = new AccessControl() {
            @Override
            public Class<? extends Annotation> annotationType() { return AccessControl.class; }
            @Override
            public String role() { return "  "; }
            @Override
            public String[] roles() { return new String[]{"TMS_ADMIN", "", null}; }
            @Override
            public String permission() { return ""; }
            @Override
            public String[] permissions() { return new String[]{"DEVICE:VIEW", "  ", null}; }
        };

        assertEquals("ALLOWED", dynamicAuthorizationAspect.checkAccessControl(joinPoint, allowedControl));
        verify(joinPoint, times(1)).proceed();

        AccessControl deniedPermControl = mockAccessControl("TMS_ADMIN", "DEVICE:DELETE");
        assertThrows(AccessDeniedException.class, () ->
                dynamicAuthorizationAspect.checkAccessControl(joinPoint, deniedPermControl));

        AccessControl emptyControl = new AccessControl() {
            @Override
            public Class<? extends Annotation> annotationType() { return AccessControl.class; }
            @Override
            public String role() { return ""; }
            @Override
            public String[] roles() { return null; }
            @Override
            public String permission() { return null; }
            @Override
            public String[] permissions() { return null; }
        };
        assertEquals("ALLOWED", dynamicAuthorizationAspect.checkAccessControl(joinPoint, emptyControl));
    }
}

