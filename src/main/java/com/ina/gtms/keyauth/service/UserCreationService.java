package com.ina.gtms.keyauth.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.gtms.keyauth.entity.UserRoleMapping;
import com.ina.gtms.keyauth.model.*;
import com.ina.gtms.keyauth.repository.UserRoleMappingRepository;
import com.ina.gtms.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.sql.Timestamp;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.regex.Pattern;

import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.utils.GTMSCommonUtils.extractBearerToken;

@Slf4j
@Service
public class UserCreationService {

    @Value("${keycloak.admin.url}")
    private String keycloakAdminUrl;

    @Value("${client.reference}")
    private String clientReference;

    private final WebClient webClient;

    private final EmailService emailService;

    private final ExecutorService executorService;

    private final UserRoleMappingRepository userRoleMappingRepository;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String USERS_PATH = "/users/";
    private static final Pattern ERROR_MESSAGE_PATTERN = Pattern.compile("\"?errorMessage\"?\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern FIELD_PATTERN = Pattern.compile("\"?field\"?\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern ERROR_DESCRIPTION_PATTERN = Pattern.compile("\"?error_description\"?\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern ERROR_PATTERN = Pattern.compile("\"?error\"?\\s*:\\s*\"([^\"]+)\"");

    public UserCreationService(WebClient.Builder webClient, EmailService emailService, ExecutorService executorService, UserRoleMappingRepository userRoleMappingRepository) {
        this.webClient = webClient.build();
        this.emailService = emailService;
        this.executorService = executorService;
        this.userRoleMappingRepository = userRoleMappingRepository;
    }

    public Mono<UserCreationResult> createUsersInKeycloak(List<UserDataRequest> userDataRequests, String frontendBaseUrl) {
        String authToken = extractBearerToken();
        int concurrency = 10;
        String clientUuid = getClientUuid(authToken);
        String merchantRoleUuid = getClientRoleId(clientUuid, MERCHANT, authToken);
        return Flux.fromIterable(userDataRequests)
                .flatMap(user -> createUserAndAssignMerchantRoleInKeycloak(user, authToken, clientUuid, merchantRoleUuid, frontendBaseUrl)
                        .onErrorResume(ex -> {
                            user.setFailedReason(ex.getMessage());
                            return Mono.just(user);
                        }), concurrency)
                .collectList()
                .map(results -> {

                    List<UserDataRequest> successfulUsers = results.stream()
                            .filter(user -> user.getFailedReason() == null)
                            .toList();

                    List<UserDataRequest> failedUsers = results.stream()
                            .filter(user -> user.getFailedReason() != null)
                            .toList();

                    return new UserCreationResult(
                            successfulUsers,
                            failedUsers
                    );
                });
    }

    public Mono<UserDataRequest> createUserAndAssignMerchantRoleInKeycloak(UserDataRequest userDataRequest, String authToken, String clientUuid, String merchantRoleUuid, String frontendBaseUrl) {

        String userCreationUrl = keycloakAdminUrl + "/users";
        int randomNumber = 100000 + RANDOM.nextInt(900000);
        UserData userData = mapToUserData(userDataRequest, randomNumber);

        return webClient.post()
                .uri(userCreationUrl)
                .header(HttpHeaders.AUTHORIZATION, authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(userData)
                .exchangeToMono(response -> {

                    if (!response.statusCode().is2xxSuccessful()) {
                        return response.bodyToMono(String.class)
                                .defaultIfEmpty("Unknown Keycloak error")
                                .flatMap(error -> {
                                    log.error("Keycloak user creation failed for username [{}]: status [{}], response body: {}",
                                            userData.getUsername(), response.statusCode(), error);
                                    String cleanMessage = extractCleanMessage(error);
                                    return Mono.error(new RuntimeException(cleanMessage));
                                });
                    }

                    String location = response.headers()
                            .header(HttpHeaders.LOCATION)
                            .stream()
                            .findFirst()
                            .orElse(null);

                    if (location == null) {
                        return Mono.error(
                                new RuntimeException(
                                        "User created but Keycloak did not return user ID"
                                )
                        );
                    }

                    String userId = location.substring(
                            location.lastIndexOf("/") + 1
                    );

                    userDataRequest.setUserId(userId);
                    log.info("created user successfully : {}", userData.getUsername());

                    CompletableFuture.runAsync(
                            () -> assignMerchantRole(userId, userData.getUsername(), authToken, clientUuid, merchantRoleUuid)
                                    .subscribe(null, error -> log.error("Failed to assign MERCHANT role", error)),
                            executorService
                    );
                    CompletableFuture.runAsync(
                            () ->  emailService.sendEmail(
                                    userData.getEmail(),
                                    "User Registration Details",
                                    emailService.constructUserRegistrationEmailBody(userData.getUsername(), randomNumber, frontendBaseUrl)
                            ),
                            executorService
                    );

                    return Mono.just(userDataRequest);
                });
    }

    private Mono<Void> assignMerchantRole(String userId, String userName, String authToken, String clientUuid, String merchantRoleUuid) {

        String roleUrl = keycloakAdminUrl
                        + USERS_PATH
                        + userId
                        + "/role-mappings/clients/"
                        + clientUuid;

        Map<String, Object> role = Map.of(
                "id", merchantRoleUuid,
                "name", MERCHANT
        );
        log.info("calling url : {}", roleUrl);
        return webClient.post()
                .uri(roleUrl)
                .header(HttpHeaders.AUTHORIZATION, authToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(List.of(role))
                .exchangeToMono(response -> {

                    if (response.statusCode().is2xxSuccessful()) {
                        log.info("Merchant role assigned to : {}", userName);
                        assignRolePermissions(userId, userName, MERCHANT);
                        return response.releaseBody();
                    }

                    return response.bodyToMono(String.class)
                            .defaultIfEmpty("Unknown error")
                            .flatMap(error -> {
                                        log.error("Merchant role assignment failed in Keycloak for user [{}]: status [{}], response body: {}",
                                                userName, response.statusCode(), error);
                                        String cleanMessage = extractCleanMessage(error);
                                        return Mono.error(new RuntimeException(cleanMessage));
                                    }
                            );
                });
    }

    public String getClientUuid(String authToken) {

        String url = keycloakAdminUrl
                        + "/clients"
                        + "?clientId=" + clientReference;

        return webClient.get()
                .uri(url)
                .header(HttpHeaders.AUTHORIZATION, authToken)
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<
                                        List<Map<String, Object>>>() {})
                .flatMap(clients -> {

                    if (clients.isEmpty()) {
                        return Mono.error(
                                new RuntimeException(
                                        "Keycloak client " + clientReference + " not found"
                                )
                        );
                    }

                    return Mono.just(
                            clients.getFirst().get("id").toString()
                    );
                })
                .block();
    }

    public String getClientRoleId(String clientUuid, String roleName, String token) {

        return webClient.get()
                .uri(keycloakAdminUrl
                        + "/clients/" + clientUuid
                        + "/roles/" + roleName)
                .header(HttpHeaders.AUTHORIZATION, token)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .map(response -> response.get("id").asText())
                .block();
    }


    public UserData mapToUserData(UserDataRequest userDataRequest, int randomNumber) {
        UserData userData = new UserData();
        userData.setUsername(userDataRequest.getUsername());
        userData.setEmail(userDataRequest.getEmail());
        userData.setFirstName(userDataRequest.getFirstName());
        userData.setLastName(userDataRequest.getLastName());
        userData.setEnabled(true);
        userData.setEmailVerified(false);

        Map<String, String> attributes = new HashMap<>(Map.ofEntries(
                Map.entry("otp", userDataRequest.isOtp() ? "yes" : "no"),
                Map.entry("locale", "")
        ));
        attributes.put("mid", StringUtils.defaultString(userDataRequest.getMid()));
        attributes.put("userType", "TMS_USER");
        userData.setAttributes(attributes);
        userData.setCredentials(
                Collections.singletonList(
                        Credential.builder()
                                .value(String.valueOf(randomNumber))
                                .type("password")
                                .temporary(Boolean.FALSE)
                                .build()));
        userData.setGroups(List.of("TMS_USER"));

        return userData;
    }

    @Transactional
    public void assignRolePermissions(String userId, String userName, String roleName) {
        Timestamp currentTimestamp = new Timestamp(System.currentTimeMillis());
        UserRoleMapping userRoleMapping = UserRoleMapping.builder()
                    .userId(userId)
                    .userName(userName)
                    .active(true)
                    .authzVersion(1L)
                    .userRoleAndDeniedPermissionsList(List.of(
                            UserRoleAndDeniedPermissions.builder()
                            .roleName(roleName)
                            .deniedPermissions(new ArrayList<>())
                            .isAnyPermissionDenied(false)
                            .build()))
                    .createdTs(currentTimestamp)
                    .updatedTs(currentTimestamp)
                    .build();
        userRoleMappingRepository.save(userRoleMapping);
    }

    public void updateUserEnableStatusInKeycloak(String userId, boolean enabled) {
        if (userId == null || userId.trim().isEmpty()) {
            log.warn("Cannot update Keycloak user enabled status: userId is null or empty");
            return;
        }

        String updateUserUrl = keycloakAdminUrl + USERS_PATH + userId;
        String authToken = extractBearerToken();
        Map<String, Object> body = Map.of("enabled", enabled);
        log.info("Updating Keycloak user {} enabled status to {}", userId, enabled);

        try {
            webClient.put()
                    .uri(updateUserUrl)
                    .header(HttpHeaders.AUTHORIZATION, authToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    .doOnSuccess(response -> {
                        log.info("Keycloak user {} enabled status updated to {}. Status: {}", userId, enabled, response.getStatusCode());
                        try {
                            userRoleMappingRepository.findByUserId(userId).ifPresent(mapping -> {
                                mapping.setActive(enabled);
                                mapping.setAuthzVersion(Optional.ofNullable(mapping.getAuthzVersion()).orElse(1L) + 1);
                                mapping.setUpdatedTs(new Timestamp(System.currentTimeMillis()));
                                userRoleMappingRepository.save(mapping);
                                log.info("Updated UserRoleMapping active status to {} for user {}", enabled, userId);
                            });
                        } catch (Exception dbEx) {
                            log.warn("Failed to update UserRoleMapping active status for user {}: {}", userId, dbEx.getMessage(), dbEx);
                        }
                    })
                    .doOnError(response -> log.info("Keycloak user {} enabled status update failed. Due to: {}", userId, response.getMessage()))
                    .block();
        } catch (Exception ex) {
            log.error("Exception while updating Keycloak user {} status to enabled={}: {}", userId, enabled, ex.getMessage(), ex);
        }
    }

    public void updateUserOtpStatusInKeycloak(String userId, boolean isOtpRequired) {
        if (userId == null || userId.trim().isEmpty()) {
            log.warn("Cannot update Keycloak user OTP status: userId is null or empty");
            return;
        }

        String userUrl = keycloakAdminUrl + USERS_PATH + userId;
        String authToken = extractBearerToken();
        log.info("Updating Keycloak user {} OTP status to {}", userId, isOtpRequired);

        try {
            JsonNode userNode = webClient.get()
                    .uri(userUrl)
                    .header(HttpHeaders.AUTHORIZATION, authToken)
                    .retrieve()
                    .bodyToMono(JsonNode.class)
                    .block();

            Map<String, Object> body = userNode != null
                    ? OBJECT_MAPPER.convertValue(userNode, new TypeReference<>() {})
                    : new HashMap<>();

            Map<String, Object> attributes = new HashMap<>();
            Object rawAttributes = body.get("attributes");
            if (rawAttributes instanceof Map<?, ?> attrMap) {
                attrMap.forEach((key, value) -> {
                    if (key != null) {
                        attributes.put(String.valueOf(key), value);
                    }
                });
            }
            attributes.put("otp", List.of(isOtpRequired ? "yes" : "no"));
            body.put("attributes", attributes);

            webClient.put()
                    .uri(userUrl)
                    .header(HttpHeaders.AUTHORIZATION, authToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    .doOnSuccess(response -> log.info("Keycloak user {} OTP status updated to {}. Status: {}", userId, isOtpRequired, response.getStatusCode()))
                    .doOnError(response -> log.warn("Keycloak user {} OTP status update failed. Due to: {}", userId, response.getMessage()))
                    .block();
        } catch (Exception ex) {
            log.error("Exception while updating Keycloak user {} status to otp={}: {}", userId, isOtpRequired, ex.getMessage(), ex);
        }
    }

    public void deleteKeycloakUser(String userId) {

        String deleteUserUrl = keycloakAdminUrl + USERS_PATH + userId;
        String authToken = extractBearerToken();
        webClient.delete()
                .uri(deleteUserUrl)
                .header(HttpHeaders.AUTHORIZATION, authToken)
                .retrieve()
                .toBodilessEntity()
                .doOnSuccess(response -> {
                    log.info("Keycloak user {} deleted. Status: {}", userId, response.getStatusCode());
                    userRoleMappingRepository.deleteByUserId(userId);
                })
                .doOnError(response -> log.info("Keycloak user {} deletion failed. Due to: {}", userId, response.getMessage()))
                .block();
    }

    public static String extractCleanMessage(String rawError) {
        if (rawError == null || rawError.trim().isEmpty()) {
            return "Keycloak request failed";
        }
        if (rawError.contains("error-username-invalid-character")) {
            return "Invalid username, please use only alphanumeric characters.";
        }

        // Try parsing JSON if braces are present
        int start = rawError.indexOf('{');
        int end = rawError.lastIndexOf('}');
        if (start != -1 && end != -1 && end > start) {
            String jsonPart = rawError.substring(start, end + 1).replace("\\\"", "\"");
            try {
                JsonNode root = OBJECT_MAPPER.readTree(jsonPart);
                if (root != null && root.isObject()) {
                    String errorMessage = root.hasNonNull("errorMessage") ? root.get("errorMessage").asText() : null;
                    String errorDescription = root.hasNonNull("error_description") ? root.get("error_description").asText() : null;
                    String error = root.hasNonNull("error") ? root.get("error").asText() : null;
                    String field = root.hasNonNull("field") ? root.get("field").asText() : null;

                    if (errorMessage != null && !errorMessage.isBlank()) {
                        if (field != null && !field.isBlank()) {
                            return field + " " + errorMessage;
                        }
                        if (errorDescription != null && !errorDescription.isBlank() && !errorDescription.equalsIgnoreCase(errorMessage)) {
                            return errorMessage + ", " + errorDescription;
                        }
                        return errorMessage;
                    }

                    if (errorDescription != null && !errorDescription.isBlank()) {
                        return errorDescription;
                    }

                    if (error != null && !error.isBlank()) {
                        return error;
                    }
                }
            } catch (Exception ignored) {
                // fall through to regex
            }
        }

        // Regex fallback
        var errMatcher = ERROR_MESSAGE_PATTERN.matcher(rawError);
        if (errMatcher.find()) {
            String msg = errMatcher.group(1);
            var fieldMatcher = FIELD_PATTERN.matcher(rawError);
            if (fieldMatcher.find()) {
                return fieldMatcher.group(1) + " " + msg;
            }
            return msg;
        }

        var descMatcher = ERROR_DESCRIPTION_PATTERN.matcher(rawError);
        if (descMatcher.find()) {
            return descMatcher.group(1);
        }

        var errorMatcher = ERROR_PATTERN.matcher(rawError);
        if (errorMatcher.find()) {
            return errorMatcher.group(1);
        }

        return rawError;
    }

}
