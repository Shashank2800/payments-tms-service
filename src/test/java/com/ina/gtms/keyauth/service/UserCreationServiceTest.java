package com.ina.gtms.keyauth.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.gtms.keyauth.model.UserCreationResult;
import com.ina.gtms.keyauth.model.UserData;
import com.ina.gtms.keyauth.model.UserDataRequest;
import com.ina.gtms.keyauth.repository.UserRoleMappingRepository;
import com.ina.gtms.service.EmailService;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings({"java:S1612"})
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserCreationServiceTest {

    @Mock
    private WebClient.Builder webClientBuilder;

    @Mock
    private WebClient webClient;

    @Mock
    private EmailService emailService;

    @Mock
    private ExecutorService executorService;

    @Mock
    private UserRoleMappingRepository userRoleMappingRepository;

    @InjectMocks
    private UserCreationService userCreationService;

    private static final String KEYCLOAK_ADMIN_URL = "http://keycloak-test/admin/realms/test";
    private static final String CLIENT_REFERENCE = "tms-client";

    WebClient.RequestHeadersUriSpec getUriSpec = mock(WebClient.RequestHeadersUriSpec.class);
    WebClient.RequestHeadersSpec headersSpec = mock(WebClient.RequestHeadersSpec.class, RETURNS_SELF);

    @BeforeEach
    void setUp() {
        when(webClientBuilder.build()).thenReturn(webClient);
        userCreationService = new UserCreationService(webClientBuilder, emailService, executorService, userRoleMappingRepository);

        ReflectionTestUtils.setField(userCreationService, "keycloakAdminUrl", KEYCLOAK_ADMIN_URL);
        ReflectionTestUtils.setField(userCreationService, "clientReference", CLIENT_REFERENCE);
    }

    @Test
    void testGetClientUuidReturnsIdOfFirstMatchingClient() {
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);

        when(webClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class)))
                .thenReturn(Mono.just(List.of(Map.of("id", "client-uuid-1", "clientId", CLIENT_REFERENCE))));

        String result = userCreationService.getClientUuid("Bearer token123");

        assertEquals("client-uuid-1", result);
    }

    @Test
    void testGetClientUuidThrowsWhenNoClientFound() {
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);

        when(webClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class)))
                .thenReturn(Mono.just(List.of()));

        RuntimeException thrown = assertThrows(RuntimeException.class, () ->
                userCreationService.getClientUuid("Bearer token123"));
        assertTrue(thrown.getMessage().contains(CLIENT_REFERENCE));
    }

    @Test
    void testGetClientRoleIdReturnsRoleIdFromResponseBody() {
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);

        JsonNode roleJson = new ObjectMapper().createObjectNode().put("id", "role-uuid-1");

        when(webClient.get()).thenReturn(getUriSpec);
        when(getUriSpec.uri(anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(JsonNode.class)).thenReturn(Mono.just(roleJson));

        String result = userCreationService.getClientRoleId("client-uuid-1", "MERCHANT", "Bearer token123");

        assertEquals("role-uuid-1", result);
    }

    private WebClient.RequestBodySpec stubPostChainUpToBodyValue() {
        WebClient.RequestBodyUriSpec postUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        WebClient.RequestBodySpec bodySpec = mock(WebClient.RequestBodySpec.class, RETURNS_SELF);

        when(webClient.post()).thenReturn(postUriSpec);
        when(postUriSpec.uri(anyString())).thenReturn(bodySpec);
        return bodySpec;
    }

    private void stubExchangeToMono(WebClient.RequestHeadersSpec spec, ClientResponse clientResponse) {
        when(spec.exchangeToMono(any(Function.class))).thenAnswer(invocation -> {
            Function<ClientResponse, Mono<?>> fn = invocation.getArgument(0);
            return fn.apply(clientResponse);
        });
    }

    @Test
    void testCreateUserAndAssignMerchantRoleSuccessSetsUserIdAndDispatchesAsyncTasks() {
        WebClient.RequestBodySpec bodySpec = stubPostChainUpToBodyValue();
        WebClient.RequestHeadersSpec exchangeSpec = mock(WebClient.RequestHeadersSpec.class);
        doReturn(exchangeSpec).when(bodySpec).bodyValue(any());

        ClientResponse clientResponse = mock(ClientResponse.class);
        when(clientResponse.statusCode()).thenReturn(HttpStatus.CREATED);
        ClientResponse.Headers headers = mock(ClientResponse.Headers.class);
        when(clientResponse.headers()).thenReturn(headers);
        when(headers.header(HttpHeaders.LOCATION)).thenReturn(List.of(KEYCLOAK_ADMIN_URL + "/users/user-id-abc"));
        stubExchangeToMono(exchangeSpec, clientResponse);

        doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(executorService).execute(any(Runnable.class));

        UserDataRequest request = new UserDataRequest();
        request.setUsername("testName");
        request.setEmail("test@example.com");

        UserDataRequest result = userCreationService.createUserAndAssignMerchantRoleInKeycloak(
                request, "Bearer token123", "client-uuid-1", "role-uuid-1", "url").block();

        assertNotNull(result);
        assertEquals("user-id-abc", result.getUserId());
        verify(executorService, times(2)).execute(any());
        verify(emailService).sendEmail(eq("test@example.com"), eq("User Registration Details"), any());
    }

    @Test
    void testCreateUserAndAssignMerchantRoleNonSuccessStatusErrors() {
        WebClient.RequestBodySpec bodySpec = stubPostChainUpToBodyValue();
        doReturn(headersSpec).when(bodySpec).bodyValue(any());

        ClientResponse clientResponse = mock(ClientResponse.class);
        when(clientResponse.statusCode()).thenReturn(HttpStatus.BAD_REQUEST);
        when(clientResponse.bodyToMono(String.class)).thenReturn(Mono.just("username already exists"));
        stubExchangeToMono(headersSpec, clientResponse);

        UserDataRequest request = new UserDataRequest();
        request.setUsername("jdoe");

        Mono<UserDataRequest> resultMono = userCreationService.createUserAndAssignMerchantRoleInKeycloak(
                request, "Bearer token123", "client-uuid-1", "role-uuid-1", "url");

        RuntimeException thrown = assertThrows(RuntimeException.class, resultMono::block);
        assertTrue(thrown.getMessage().contains("username already exists"));
        verifyNoInteractions(executorService);
    }

    @Test
    void testCreateUserAndAssignMerchantRoleMissingLocationHeaderErrors() {
        WebClient.RequestBodySpec bodySpec = stubPostChainUpToBodyValue();
        doReturn(headersSpec).when(bodySpec).bodyValue(any());

        ClientResponse clientResponse = mock(ClientResponse.class);
        when(clientResponse.statusCode()).thenReturn(HttpStatus.CREATED);
        ClientResponse.Headers headers = mock(ClientResponse.Headers.class);
        when(clientResponse.headers()).thenReturn(headers);
        when(headers.header(HttpHeaders.LOCATION)).thenReturn(List.of());
        stubExchangeToMono(headersSpec, clientResponse);

        UserDataRequest request = new UserDataRequest();
        request.setUsername("jdoe");

        Mono<UserDataRequest> resultMono = userCreationService.createUserAndAssignMerchantRoleInKeycloak(
                request, "Bearer token123", "client-uuid-1", "role-uuid-1", "url");

        RuntimeException thrown = assertThrows(RuntimeException.class, resultMono::block);
        assertTrue(thrown.getMessage().contains("did not return user ID"));
        verifyNoInteractions(executorService);
    }

    @Test
    void testAssignMerchantRoleSuccessCompletes() {
        WebClient.RequestBodySpec bodySpec = stubPostChainUpToBodyValue();
        doReturn(headersSpec).when(bodySpec).bodyValue(any());

        ClientResponse clientResponse = mock(ClientResponse.class);
        when(clientResponse.statusCode()).thenReturn(HttpStatus.OK);
        when(clientResponse.releaseBody()).thenReturn(Mono.empty());
        stubExchangeToMono(headersSpec, clientResponse);

        Mono<Void> result = ReflectionTestUtils.invokeMethod(userCreationService, "assignMerchantRole",
                "user-id-abc", "jdoe", "Bearer token123", "client-uuid-1", "role-uuid-1");

        assertDoesNotThrow(() -> result.block());
        verify(clientResponse).releaseBody();
    }

    @Test
    void testAssignMerchantRoleFailureErrors() {
        WebClient.RequestBodySpec bodySpec = stubPostChainUpToBodyValue();
        doReturn(headersSpec).when(bodySpec).bodyValue(any());

        ClientResponse clientResponse = mock(ClientResponse.class);
        when(clientResponse.statusCode()).thenReturn(HttpStatus.FORBIDDEN);
        when(clientResponse.bodyToMono(String.class)).thenReturn(Mono.just("insufficient permissions"));
        stubExchangeToMono(headersSpec, clientResponse);

        Mono<Void> result = ReflectionTestUtils.invokeMethod(userCreationService, "assignMerchantRole",
                "user-id-abc", "jdoe", "Bearer token123", "client-uuid-1", "role-uuid-1");

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> result.block());
        assertTrue(thrown.getMessage().contains("insufficient permissions"));
    }

    @Test
    void testCreateUsersInKeycloakPartitionsSuccessfulAndFailedUsers() {
        UserCreationService spyService = spy(userCreationService);

        UserDataRequest user1 = new UserDataRequest();
        user1.setUsername("user1");
        UserDataRequest user2 = new UserDataRequest();
        user2.setUsername("user2");
        UserDataRequest user3 = new UserDataRequest();
        user3.setUsername("user3");

        doReturn("client-uuid-1").when(spyService).getClientUuid(anyString());
        doReturn("role-uuid-1").when(spyService).getClientRoleId(anyString(), anyString(), anyString());

        doReturn(Mono.just(user1)).when(spyService)
                .createUserAndAssignMerchantRoleInKeycloak(eq(user1), anyString(), anyString(), anyString(), anyString());
        doReturn(Mono.error(new RuntimeException("boom"))).when(spyService)
                .createUserAndAssignMerchantRoleInKeycloak(eq(user2), anyString(), anyString(), anyString(), anyString());
        doReturn(Mono.just(user3)).when(spyService)
                .createUserAndAssignMerchantRoleInKeycloak(eq(user3), anyString(), anyString(), anyString(), anyString());
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            UserCreationResult result = spyService.createUsersInKeycloak(List.of(user1, user2, user3), "http://frontend-url").block();

            assertNotNull(result);
            assertEquals(List.of(user1, user3), result.getSuccessfulUsers());
            assertEquals(List.of(user2), result.getFailedUsers());
            assertEquals("boom", user2.getFailedReason());
            assertNull(user1.getFailedReason());
        }
    }

    @Test
    void testCreateUsersInKeycloakAllUsersSuccessfulYieldsEmptyFailedList() {
        UserCreationService spyService = spy(userCreationService);

        UserDataRequest user1 = new UserDataRequest();
        user1.setUsername("user1");

        doReturn("client-uuid-1").when(spyService).getClientUuid(anyString());
        doReturn("role-uuid-1").when(spyService).getClientRoleId(anyString(), anyString(), anyString());
        doReturn(Mono.just(user1)).when(spyService)
                .createUserAndAssignMerchantRoleInKeycloak(eq(user1), anyString(), anyString(), anyString(), anyString());
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            UserCreationResult result = spyService.createUsersInKeycloak(List.of(user1), "http://frontend-url").block();

            assertNotNull(result);
            assertEquals(List.of(user1), result.getSuccessfulUsers());
            assertTrue(result.getFailedUsers().isEmpty());
        }
    }

    private WebClient.RequestHeadersSpec stubDeleteChainUpToRetrieve() {
        WebClient.RequestHeadersUriSpec deleteUriSpec = mock(WebClient.RequestHeadersUriSpec.class);

        when(webClient.delete()).thenReturn(deleteUriSpec);
        when(deleteUriSpec.uri(anyString())).thenReturn(headersSpec);
        return headersSpec;
    }

    @Test
    void testUpdateUserEnableStatusInKeycloakSuccess() {
        UserCreationService spyService = spy(userCreationService);
        WebClient.RequestBodyUriSpec putUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        when(webClient.put()).thenReturn(putUriSpec);
        when(putUriSpec.uri(anyString())).thenReturn(putUriSpec);
        when(putUriSpec.header(anyString(), anyString())).thenReturn(putUriSpec);
        when(putUriSpec.contentType(any())).thenReturn(putUriSpec);
        when(putUriSpec.bodyValue(any())).thenReturn(headersSpec);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()));

        when(userRoleMappingRepository.findByUserId("user-123")).thenReturn(Optional.empty());

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            assertDoesNotThrow(() -> spyService.updateUserEnableStatusInKeycloak("user-123", true));
            assertDoesNotThrow(() -> spyService.updateUserEnableStatusInKeycloak("user-123", false));
        }
    }

    @Test
    void testUpdateUserOtpStatusInKeycloakSuccess() {
        UserCreationService spyService = spy(userCreationService);
        WebClient.RequestHeadersUriSpec getSpec = mock(WebClient.RequestHeadersUriSpec.class);
        WebClient.RequestHeadersSpec getHeaders = mock(WebClient.RequestHeadersSpec.class);
        WebClient.ResponseSpec getResponseSpec = mock(WebClient.ResponseSpec.class);

        when(webClient.get()).thenReturn(getSpec);
        when(getSpec.uri(anyString())).thenReturn(getHeaders);
        when(getHeaders.header(anyString(), anyString())).thenReturn(getHeaders);
        when(getHeaders.retrieve()).thenReturn(getResponseSpec);
        when(getResponseSpec.bodyToMono(JsonNode.class)).thenReturn(Mono.just(new ObjectMapper().createObjectNode()));

        WebClient.RequestBodyUriSpec putUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        when(webClient.put()).thenReturn(putUriSpec);
        when(putUriSpec.uri(anyString())).thenReturn(putUriSpec);
        when(putUriSpec.header(anyString(), anyString())).thenReturn(putUriSpec);
        when(putUriSpec.contentType(any())).thenReturn(putUriSpec);
        when(putUriSpec.bodyValue(any())).thenReturn(headersSpec);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            assertDoesNotThrow(() -> spyService.updateUserOtpStatusInKeycloak("user-123", true));
            assertDoesNotThrow(() -> spyService.updateUserOtpStatusInKeycloak("user-123", false));
        }
    }

    @Test
    void testUpdateUserOtpStatusInKeycloakBlankUserId() {
        assertDoesNotThrow(() -> userCreationService.updateUserOtpStatusInKeycloak(null, true));
        assertDoesNotThrow(() -> userCreationService.updateUserOtpStatusInKeycloak("", true));
    }

    @Test
    void testDeleteKeycloakUserSuccessCompletesWithoutThrowing() {
        UserCreationService spyService = spy(userCreationService);
        headersSpec = stubDeleteChainUpToRetrieve();
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()));
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            assertDoesNotThrow(() -> spyService.deleteKeycloakUser("user-id-abc"));
        }
    }

    @Test
    void testDeleteKeycloakUserPropagatesErrorFromWebClient() {
        UserCreationService spyService = spy(userCreationService);
        headersSpec = stubDeleteChainUpToRetrieve();
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.error(new RuntimeException("user not found")));
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            RuntimeException thrown = assertThrows(RuntimeException.class, () ->
                    spyService.deleteKeycloakUser("user-id-missing"));
            assertEquals("user not found", thrown.getMessage());
        }
    }

    @Test
    void testMapToUserData() {
        UserDataRequest request = new UserDataRequest();
        request.setUsername("testuser");
        request.setEmail("test@example.com");
        request.setFirstName("First");
        request.setLastName("Last");
        request.setOtp(true);
        request.setMid("12345");

        UserData userData = userCreationService.mapToUserData(request, 123456);

        assertNotNull(userData);
        assertEquals("testuser", userData.getUsername());
        assertEquals("test@example.com", userData.getEmail());
        assertEquals("First", userData.getFirstName());
        assertEquals("Last", userData.getLastName());
        assertTrue(userData.isEnabled());
        assertFalse(userData.isEmailVerified());
        assertEquals("yes", userData.getAttributes().get("otp"));
        assertEquals("12345", userData.getAttributes().get("mid"));
        assertEquals("123456", userData.getCredentials().getFirst().getValue());
        assertEquals(List.of("TMS_USER"), userData.getGroups());
    }

    @Test
    void testExtractCleanMessageUserExistsWithSameEmail() {
        String json = "{\"errorMessage\":\"User exists with same email\"}";
        String result = UserCreationService.extractCleanMessage(json);
        assertEquals("User exists with same email", result);
    }

    @Test
    void testExtractCleanMessageWrappedConflict() {
        String wrapped = "User creation failed: 409 CONFLICT - {\"errorMessage\":\"User exists with same email\"}";
        String result = UserCreationService.extractCleanMessage(wrapped);
        assertEquals("User exists with same email", result);
    }

    @Test
    void testExtractCleanMessageWithField() {
        String json = "{\"field\":\"username\",\"errorMessage\":\"already exists\"}";
        String result = UserCreationService.extractCleanMessage(json);
        assertEquals("username already exists", result);
    }

    @Test
    void testExtractCleanMessageErrorDescription() {
        String json = "{\"error\":\"invalid_grant\",\"error_description\":\"Invalid user credentials\"}";
        String result = UserCreationService.extractCleanMessage(json);
        assertEquals("Invalid user credentials", result);
    }

    @Test
    void testUpdateUserEnableStatusInKeycloakBlankOrNullUserId() {
        assertDoesNotThrow(() -> userCreationService.updateUserEnableStatusInKeycloak(null, true));
        assertDoesNotThrow(() -> userCreationService.updateUserEnableStatusInKeycloak("   ", false));
        verifyNoInteractions(webClient);
    }

    @Test
    void testUpdateUserEnableStatusInKeycloakUpdatesMappingAndHandlesDbOrWebClientErrors() {
        WebClient.RequestBodyUriSpec putUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        when(webClient.put()).thenReturn(putUriSpec);
        when(putUriSpec.uri(anyString())).thenReturn(putUriSpec);
        when(putUriSpec.header(anyString(), anyString())).thenReturn(putUriSpec);
        when(putUriSpec.contentType(any())).thenReturn(putUriSpec);
        when(putUriSpec.bodyValue(any())).thenReturn(headersSpec);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()))
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()))
                .thenReturn(Mono.error(new RuntimeException("Keycloak error")));

        com.ina.gtms.keyauth.entity.UserRoleMapping mapping = com.ina.gtms.keyauth.entity.UserRoleMapping.builder()
                .userId("user-123")
                .userName("u1")
                .active(true)
                .authzVersion(2L)
                .build();
        when(userRoleMappingRepository.findByUserId("user-123")).thenReturn(Optional.of(mapping));
        when(userRoleMappingRepository.save(any())).thenReturn(mapping).thenThrow(new RuntimeException("DB error"));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            userCreationService.updateUserEnableStatusInKeycloak("user-123", false);
            assertFalse(mapping.isActive());
            assertEquals(3L, mapping.getAuthzVersion());

            assertDoesNotThrow(() -> userCreationService.updateUserEnableStatusInKeycloak("user-123", true));
            assertDoesNotThrow(() -> userCreationService.updateUserEnableStatusInKeycloak("user-123", true));
        }
    }

    @Test
    void testUpdateUserOtpStatusInKeycloakWithNullNodeExistingAttributesAndException() {
        WebClient.RequestHeadersUriSpec getSpec = mock(WebClient.RequestHeadersUriSpec.class);
        WebClient.RequestHeadersSpec getHeaders = mock(WebClient.RequestHeadersSpec.class);
        WebClient.ResponseSpec getResponseSpec = mock(WebClient.ResponseSpec.class);
        when(webClient.get()).thenReturn(getSpec);
        when(getSpec.uri(anyString())).thenReturn(getHeaders);
        when(getHeaders.header(anyString(), anyString())).thenReturn(getHeaders);
        when(getHeaders.retrieve()).thenReturn(getResponseSpec);

        com.fasterxml.jackson.databind.node.ObjectNode userWithAttrs = new ObjectMapper().createObjectNode();
        com.fasterxml.jackson.databind.node.ObjectNode attrs = new ObjectMapper().createObjectNode();
        attrs.putArray("locale").add("en");
        userWithAttrs.set("attributes", attrs);

        when(getResponseSpec.bodyToMono(JsonNode.class))
                .thenReturn(Mono.empty())
                .thenReturn(Mono.just(userWithAttrs))
                .thenReturn(Mono.error(new RuntimeException("Timeout")));

        WebClient.RequestBodyUriSpec putUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        when(webClient.put()).thenReturn(putUriSpec);
        when(putUriSpec.uri(anyString())).thenReturn(putUriSpec);
        when(putUriSpec.header(anyString(), anyString())).thenReturn(putUriSpec);
        when(putUriSpec.contentType(any())).thenReturn(putUriSpec);
        when(putUriSpec.bodyValue(any())).thenReturn(headersSpec);
        WebClient.ResponseSpec responseSpec = mock(WebClient.ResponseSpec.class);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.toBodilessEntity())
                .thenReturn(Mono.just(org.springframework.http.ResponseEntity.noContent().build()))
                .thenReturn(Mono.error(new RuntimeException("Put failed")));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            assertDoesNotThrow(() -> userCreationService.updateUserOtpStatusInKeycloak("user-123", true));
            assertDoesNotThrow(() -> userCreationService.updateUserOtpStatusInKeycloak("user-123", false));
            assertDoesNotThrow(() -> userCreationService.updateUserOtpStatusInKeycloak("user-123", true));
        }
    }

    @Test
    void testExtractCleanMessageAdditionalBranches() {
        assertEquals("Keycloak request failed", UserCreationService.extractCleanMessage(null));
        assertEquals("Keycloak request failed", UserCreationService.extractCleanMessage("   "));
        assertEquals("Invalid username, please use only alphanumeric characters.",
                UserCreationService.extractCleanMessage("error-username-invalid-character"));
        assertEquals("Bad input, Missing field",
                UserCreationService.extractCleanMessage("{\"errorMessage\":\"Bad input\",\"error_description\":\"Missing field\"}"));
        assertEquals("invalid_client",
                UserCreationService.extractCleanMessage("{\"error\":\"invalid_client\"}"));

        // Regex fallbacks on malformed JSON
        assertEquals("username already taken",
                UserCreationService.extractCleanMessage("{\"field\":\"username\",\"errorMessage\":\"already taken\", broken"));
        assertEquals("only msg",
                UserCreationService.extractCleanMessage("{\"errorMessage\":\"only msg\", broken"));
        assertEquals("desc msg",
                UserCreationService.extractCleanMessage("{\"error_description\":\"desc msg\", broken"));
        assertEquals("err msg",
                UserCreationService.extractCleanMessage("{\"error\":\"err msg\", broken"));
        assertEquals("Plain failure text", UserCreationService.extractCleanMessage("Plain failure text"));
    }

}