package com.ina.gtms.security.authz.service;

import com.ina.gtms.security.authz.circuit.AuthzCircuitBreaker;
import com.ina.gtms.security.authz.model.InternalAuthzRequest;
import com.ina.gtms.security.authz.model.UserAuthzData;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.*;

@Service
@Slf4j
public class DynamicAuthorizationService {

    public static final String AUTHZ_KEY_PREFIX = "tms:authz:user:";
    public static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String USER_NOT_REGISTERED_MSG = "User not registered in role mapping";
    private static final String USER_DEACTIVATED_MSG = "User account is deactivated";
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final RedisTemplate<String, UserAuthzData> userAuthzRedisTemplate;
    private final WebClient.Builder webClientBuilder;
    private final AuthzCircuitBreaker circuitBreaker;

    @Value("${keyauth.internal.authz-url:http://localhost:9090/api/internal/authz/getUserAuthz}")
    private String keyAuthInternalAuthzUrl;

    @Autowired
    public DynamicAuthorizationService(RedisTemplate<String, UserAuthzData> userAuthzRedisTemplate,
                                       WebClient.Builder webClientBuilder,
                                       @Autowired(required = false) AuthzCircuitBreaker circuitBreaker) {
        this.userAuthzRedisTemplate = userAuthzRedisTemplate;
        this.webClientBuilder = webClientBuilder;
        this.circuitBreaker = circuitBreaker != null ? circuitBreaker : new AuthzCircuitBreaker();
    }

    public DynamicAuthorizationService(RedisTemplate<String, UserAuthzData> userAuthzRedisTemplate,
                                       WebClient.Builder webClientBuilder) {
        this(userAuthzRedisTemplate, webClientBuilder, new AuthzCircuitBreaker());
    }

    public UserAuthzData getCurrentUserAuthorization() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("User is not authenticated");
        }
        Object principal = authentication.getPrincipal();
        if (!(principal instanceof Jwt jwt)) {
            throw new AccessDeniedException("Invalid authentication principal token");
        }
        String userId = jwt.getSubject();
        if (userId == null || userId.trim().isEmpty()) {
            throw new AccessDeniedException("Cannot extract subject identifier from token");
        }
        return getUserAuthorization(userId);
    }

    public UserAuthzData getUserAuthorization(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            throw new AccessDeniedException("User identifier is required for authorization");
        }
        // 1. Try Redis cache
        try {
            String cacheKey = AUTHZ_KEY_PREFIX + userId;
            UserAuthzData cached = userAuthzRedisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                log.debug("Dynamic authorization cache hit for user: {}", userId);
                return cached;
            }
        } catch (Exception e) {
            log.warn("Redis cache read failure for user {}: {}. Falling back to authoritative service.", userId, e.getMessage());
        }

        // 2. Fetch from authoritative key-auth-service via internal POST (guarded by Circuit Breaker)
        if (!circuitBreaker.allowRequest()) {
            log.error("Authz Circuit Breaker is OPEN. Rejecting authz request for user {} fast (<1ms).", userId);
            throw new AccessDeniedException("Authorization service is currently unavailable");
        }

        String correlationId = resolveCorrelationId();
        try {
            log.info("[Trace: {}] Fetching authoritative dynamic authorization for user: {} from {}",
                    correlationId, userId, keyAuthInternalAuthzUrl);
            UserAuthzData fetched = webClientBuilder.build()
                    .post()
                    .uri(keyAuthInternalAuthzUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header(CORRELATION_ID_HEADER, correlationId)
                    .bodyValue(new InternalAuthzRequest(userId))
                    .retrieve()
                    .bodyToMono(UserAuthzData.class)
                    .timeout(Duration.ofSeconds(4))
                    .block();

            if (fetched == null) {
                log.error("[Trace: {}] Authoritative service returned null authorization for user: {}", correlationId, userId);
                circuitBreaker.recordFailure();
                throw new AccessDeniedException("Authorization data not found");
            }

            circuitBreaker.recordSuccess();

            // 3. Write to Redis cache
            try {
                String cacheKey = AUTHZ_KEY_PREFIX + userId;
                userAuthzRedisTemplate.opsForValue().set(cacheKey, fetched, DEFAULT_TTL);
                log.info("[Trace: {}] Cached dynamic authorization for user: {} (active: {}, version: {})",
                        correlationId, userId, fetched.isActive(), fetched.getAuthzVersion());
            } catch (Exception e) {
                log.warn("[Trace: {}] Failed to write authorization to Redis for user {}: {}", correlationId, userId, e.getMessage());
            }

            return fetched;
        } catch (AccessDeniedException ade) {
            throw ade;
        } catch (Exception e) {
            circuitBreaker.recordFailure();
            log.error("[Trace: {}] Failed to query authoritative authorization for user {}: {}. Failing closed.",
                    correlationId, userId, e.getMessage());
            throw new AccessDeniedException("Authorization service is currently unavailable");
        }
    }

    private String resolveCorrelationId() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                HttpServletRequest request = attrs.getRequest();
                String headerVal = request.getHeader(CORRELATION_ID_HEADER);
                if (headerVal != null && !headerVal.trim().isEmpty()) {
                    return headerVal.trim();
                }
                String reqId = request.getHeader("X-Request-ID");
                if (reqId != null && !reqId.trim().isEmpty()) {
                    return reqId.trim();
                }
            }
        } catch (Exception ex) {
            log.debug("Unable to resolve correlation ID from request attributes", ex);
        }
        return UUID.randomUUID().toString();
    }

    public boolean hasPermission(String requiredPermission) {
        if (requiredPermission == null || requiredPermission.trim().isEmpty()) {
            return false;
        }
        UserAuthzData authz = getCurrentUserAuthorization();

        // 1. Check if user is registered in role mapping or roles were removed
        if (!authz.isRegisteredInRoleMapping() || (authz.getRoles() != null && authz.getRoles().isEmpty())) {
            log.warn("User {} is not registered in role mapping or roles were removed. Denying permission: {}",
                    authz.getUserId(), requiredPermission);
            throw new AccessDeniedException(USER_NOT_REGISTERED_MSG);
        }

        // 2. Check if user account is deactivated
        if (!authz.isActive()) {
            log.warn("User {} is deactivated. Denying permission: {}", authz.getUserId(), requiredPermission);
            throw new AccessDeniedException(USER_DEACTIVATED_MSG);
        }
        Set<String> userPerms = authz.getPermissions();
        if (userPerms == null || userPerms.isEmpty()) {
            return false;
        }
        String normalized = requiredPermission.trim().toUpperCase();
        if (userPerms.contains(normalized)) {
            return true;
        }
        // Alias check: VIEW <-> READ
        if (normalized.endsWith(":VIEW")) {
            String readVariant = normalized.substring(0, normalized.length() - 4) + "READ";
            if (userPerms.contains(readVariant)) return true;
        } else if (normalized.endsWith(":READ")) {
            String viewVariant = normalized.substring(0, normalized.length() - 4) + "VIEW";
            if (userPerms.contains(viewVariant)) return true;
        }
        return false;
    }

    public boolean hasAnyRole(Collection<String> allowedRoles) {
        if (allowedRoles == null || allowedRoles.isEmpty()) {
            return false;
        }
        UserAuthzData authz = getCurrentUserAuthorization();

        // 1. Check if user is registered in role mapping or roles were removed
        if (!authz.isRegisteredInRoleMapping() || (authz.getRoles() != null && authz.getRoles().isEmpty())) {
            log.warn("User {} is not registered in role mapping or roles were removed. Denying role check.",
                    authz.getUserId());
            throw new AccessDeniedException(USER_NOT_REGISTERED_MSG);
        }

        // 2. Check if user account is deactivated
        if (!authz.isActive()) {
            log.warn("User {} is deactivated. Denying role check.", authz.getUserId());
            throw new AccessDeniedException(USER_DEACTIVATED_MSG);
        }
        List<String> userRoles = authz.getRoles();
        if (userRoles == null || userRoles.isEmpty()) {
            return false;
        }
        Set<String> normalizedUserRoles = new HashSet<>();
        for (String r : userRoles) {
            if (r != null) normalizedUserRoles.add(r.trim().toUpperCase());
        }
        for (String role : allowedRoles) {
            if (role != null && normalizedUserRoles.contains(role.trim().toUpperCase())) {
                return true;
            }
        }
        return false;
    }

    public List<String> getUserRoles() {
        try {
            UserAuthzData authz = getCurrentUserAuthorization();
            if (!authz.isRegisteredInRoleMapping() || (authz.getRoles() != null && authz.getRoles().isEmpty())) {
                log.warn("User {} is not registered in role mapping.", authz.getUserId());
                throw new AccessDeniedException(USER_NOT_REGISTERED_MSG);
            }
            if (!authz.isActive()) {
                log.warn("User {} is deactivated. Cannot retrieve roles.", authz.getUserId());
                throw new AccessDeniedException(USER_DEACTIVATED_MSG);
            }
            return authz.getRoles() != null ? authz.getRoles() : Collections.emptyList();
        } catch (AccessDeniedException ade) {
            throw ade;
        } catch (Exception e) {
            log.debug("Could not fetch dynamic roles: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}

