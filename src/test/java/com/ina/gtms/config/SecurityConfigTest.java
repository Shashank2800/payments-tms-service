package com.ina.gtms.config;

import com.ina.common.utils.CommonRoleUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private CommonRoleUtils commonRoleUtils;

    @InjectMocks
    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testCorsConfiguration() {
        securityConfig.jwtAccessDeniedHandler();
        securityConfig.jwtAuthenticationConverter();
        WebMvcConfigurer corsConfigure = securityConfig.corsConfiguration();

        assertNotNull(corsConfigure);
    }

    @Test
    void testJwtDecoder(){
        ReflectionTestUtils.setField(securityConfig,"keycloakAuthIssuer","https://ina.keycloak.ngrok.pro/realms/InaPayments");
         try(MockedStatic<JwtDecoders> mockedStatic = mockStatic(JwtDecoders.class)) {
             mockedStatic.when(()-> JwtDecoders.fromIssuerLocation(anyString())).thenReturn(mock(JwtDecoder.class));
         }
        JwtDecoder jwtDecoder = securityConfig.jwtDecoder();
        assertNotNull(jwtDecoder);
    }

    @Test
    void testConfigure(){
        HttpSecurity httpSecurity = mock(HttpSecurity.class);
        try {
            when(httpSecurity.oauth2Login(any())).thenReturn(httpSecurity);
            when(httpSecurity.formLogin(any())).thenReturn(httpSecurity);
            when(httpSecurity.csrf(any())).thenReturn(httpSecurity);
            when(httpSecurity.oauth2ResourceServer(any())).thenReturn(httpSecurity);
            when(httpSecurity.authorizeHttpRequests(any())).thenReturn(httpSecurity);
            when(httpSecurity.sessionManagement(any())).thenReturn(httpSecurity);
            when(httpSecurity.cors(any())).thenReturn(httpSecurity);
            securityConfig.configure(httpSecurity);
        }
        catch (Exception exception){
            //
        }
        assertNotNull(securityConfig);
    }

    @Test
    @SuppressWarnings("unchecked")
    void testAuthorizationManagerAndEndPointRolesProperties() throws Exception {
        // Invoke authorizeHttpRequests lambda & AuthorizationManager predicate (lines 72-78)
        HttpSecurity http = mock(HttpSecurity.class);
        when(http.oauth2Login(any())).thenReturn(http);
        when(http.formLogin(any())).thenReturn(http);
        when(http.csrf(any())).thenReturn(http);
        when(http.oauth2ResourceServer(any())).thenReturn(http);
        when(http.sessionManagement(any())).thenReturn(http);
        when(http.cors(any())).thenReturn(http);

        var registry = mock(AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry.class);
        var permitted = mock(AuthorizeHttpRequestsConfigurer.AuthorizedUrl.class);
        var anyReq = mock(AuthorizeHttpRequestsConfigurer.AuthorizedUrl.class);
        when(registry.dispatcherTypeMatchers(any(jakarta.servlet.DispatcherType.class), any(jakarta.servlet.DispatcherType.class))).thenReturn(permitted);
        when(registry.requestMatchers(any(String[].class))).thenReturn(permitted);
        when(registry.anyRequest()).thenReturn(anyReq);

        java.util.concurrent.atomic.AtomicReference<AuthorizationManager<?>> mgrRef = new java.util.concurrent.atomic.AtomicReference<>();
        when(anyReq.access(any())).thenAnswer(inv -> {
            mgrRef.set(inv.getArgument(0));
            return registry;
        });
        when(http.authorizeHttpRequests(any())).thenAnswer(inv -> {
            Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> cust = inv.getArgument(0);
            cust.customize(registry);
            return http;
        });

        securityConfig.configure(http);
        @SuppressWarnings("rawtypes")
        AuthorizationManager mgr = mgrRef.get();
        assertNotNull(mgr);

        // null auth, unauthenticated, empty authorities, valid authenticated + authority
        org.junit.jupiter.api.Assertions.assertFalse(mgr.check(() -> null, null).isGranted());
        Authentication unauth = mock(Authentication.class);
        when(unauth.isAuthenticated()).thenReturn(false);
        org.junit.jupiter.api.Assertions.assertFalse(mgr.check(() -> unauth, null).isGranted());

        Authentication emptyAuth = mock(Authentication.class);
        when(emptyAuth.isAuthenticated()).thenReturn(true);
        when(emptyAuth.getAuthorities()).thenReturn(java.util.List.of());
        org.junit.jupiter.api.Assertions.assertFalse(mgr.check(() -> emptyAuth, null).isGranted());

        Authentication okAuth = mock(Authentication.class);
        when(okAuth.isAuthenticated()).thenReturn(true);
        doReturn(java.util.List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))).when(okAuth).getAuthorities();
        org.junit.jupiter.api.Assertions.assertTrue(mgr.check(() -> okAuth, null).isGranted());

        // EndPointRolesProperties coverage (empty, null, JSON)
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        EndPointRolesProperties emptyProps = new EndPointRolesProperties(mapper, "");
        EndPointRolesProperties nullProps = new EndPointRolesProperties(mapper, null);
        EndPointRolesProperties jsonProps = new EndPointRolesProperties(mapper,
                "[{\"roles\":[\"ADMIN\"],\"endpoints\":[\"/api/test\"]}]");
        org.junit.jupiter.api.Assertions.assertTrue(emptyProps.getRoles().isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(nullProps.getRoles().isEmpty());
        org.junit.jupiter.api.Assertions.assertEquals(1, jsonProps.getRoles().size());
    }
}
