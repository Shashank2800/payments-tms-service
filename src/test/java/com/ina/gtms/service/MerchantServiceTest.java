package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.*;
import com.ina.gtms.entity.MaxDeviceCountRequestDetails;
import com.ina.gtms.entity.MaxRkiCountRequestDetails;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.keyauth.model.UserCreationResult;
import com.ina.gtms.keyauth.service.UserCreationService;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantInfo;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantRequest;
import com.ina.gtms.model.merchant.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import reactor.core.publisher.Mono;

import java.util.concurrent.Executor;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.ConstraintViolation;
import java.util.concurrent.ExecutorService;

import com.ina.gtms.keyauth.model.UserDataRequest;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getMerchantDetails;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(SpringExtension.class)
class MerchantServiceTest {

        @Mock
        private UserCreationService userCreationService;

        @Mock
        private MerchantDetailsRepository merchantDetailsRepository;

        @Mock
        private DeviceDetailsRepository deviceDetailsRepository;

        @Mock
        private StoreDetailsRepository storeDetailsRepository;

        @Mock
        private AcquirerTnxDetailsRepository acquirerDetailsRepository;

        @Mock
        private AuditDetailsRepository auditDetailsRepository;

        @Mock
        private InaPayMessages messages;

        @Mock
        private DeviceMngService deviceMngService;

        @Mock
        private MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

        @Mock
        private MaxRkiCountRequestRepository maxRkiCountRequestRepository;

        @Mock
        private ExecutorService executorService;

        @Mock
        private BulkJobService bulkJobService;

        @Mock
        private Executor bulkExecutor;

        @InjectMocks
        private MerchantService merchantService;

        @Test
        void addMerchantWithSuccess() {
                MerchantCreateRequest merchantRequest = new MerchantCreateRequest();
                merchantRequest.setMerchantInfo(MerchantInfo.builder().maxDeviceCount("10").maxRkiCount("10")
                                .name("Merchant").merchantGivenId("123451234512345").isOtpRequired("false").build());
                merchantRequest.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(userCreationService.createUserAndAssignMerchantRoleInKeycloak(any(), any(), any(), any(), any()))
                                .thenReturn(Mono.just(getUserDataRequestList().getFirst()));
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(MerchantDetails.builder().id(UUID.randomUUID()).maxDeviceCount(10)
                                                .currentDeviceCount(5).maxRkiCount(10).currentRkiCount(10).build());
                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                        mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList()))
                                        .thenReturn(getUserDataRequestList());
                        MerchantResponse merchantResponse = merchantService.addMerchant(merchantRequest);
                        assertNotNull(merchantResponse);
                        verify(merchantDetailsRepository, times(2)).save(any(MerchantDetails.class));
                }
        }

        @Test
        void addMerchantThrowsCommonFileUploadExceptionWhenKeycloakFails() {
                MerchantCreateRequest merchantRequest = new MerchantCreateRequest();
                merchantRequest.setMerchantInfo(MerchantInfo.builder().maxDeviceCount("10").maxRkiCount("10")
                                .name("Merchant").merchantGivenId("123451234512345").isOtpRequired("false").build());
                merchantRequest.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(userCreationService.createUserAndAssignMerchantRoleInKeycloak(any(), any(), any(), any(), any()))
                                .thenThrow(new RuntimeException("Keycloak connection error"));
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(MerchantDetails.builder().id(UUID.randomUUID()).maxDeviceCount(10)
                                                .currentDeviceCount(5).maxRkiCount(10).currentRkiCount(10).build());
                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                        mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList()))
                                        .thenReturn(getUserDataRequestList());
                        assertThrows(CommonFileUploadException.class,
                                        () -> merchantService.addMerchant(merchantRequest));
                        verify(merchantDetailsRepository).delete(any(MerchantDetails.class));
                }
        }

        @Test
        void addMerchantWithInvalidMerchantName() {
                MerchantCreateRequest merchantCreateRequest = getMerchantCreateRequest();
                prepareMockJwt();
                doReturn(Boolean.TRUE).when(merchantDetailsRepository)
                                .existsByNameAndIsDeleted(anyString(), eq(Boolean.FALSE));
                MerchantDetails merchantDetails = new MerchantDetails();
                merchantDetails.setId(null);
                when(merchantDetailsRepository.save(any())).thenReturn(merchantDetails);
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.addMerchant(merchantCreateRequest));
                assertEquals(DUPLICATE_MERCHANT_NAME, exception.getCode(), "TMS-7050");
        }

        @Test
        void addMerchantWithInvalidMerchantGivenId() {
                MerchantCreateRequest merchantCreateRequest = getMerchantCreateRequest();
                prepareMockJwt();
                doReturn(Boolean.TRUE).when(merchantDetailsRepository)
                                .existsByMerchantGivenIdAndIsDeleted(anyString(), eq(Boolean.FALSE));
                MerchantDetails merchantDetails = new MerchantDetails();
                merchantDetails.setId(null);
                when(merchantDetailsRepository.save(any())).thenReturn(merchantDetails);
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.addMerchant(merchantCreateRequest));
                assertEquals(DUPLICATE_MERCHANT_GIVEN_ID, exception.getCode(), "TMS-7051");
        }

        @Test
        void updateMerchantWithSuccess() {
                MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(MerchantDetails.builder().id(UUID.randomUUID()).build());
                MerchantResponse merchantResponse = merchantService.updateMerchant(merchantUpdateRequest);
                assertNotNull(merchantResponse);
                verify(merchantDetailsRepository).save(any(MerchantDetails.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void updateMerchantWithIsOtpRequired() {
                MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
                merchantUpdateRequest.setIsOtpRequired("true");
                prepareMockJwt();
                MerchantDetails existingMerchant = MerchantDetails.builder()
                                .id(UUID.randomUUID())
                                .userId("kc-user-123")
                                .isOtpRequired(false)
                                .build();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(existingMerchant));
                when(merchantDetailsRepository.save(any()))
                                .thenAnswer(inv -> inv.getArgument(0));

                MerchantResponse merchantResponse = merchantService.updateMerchant(merchantUpdateRequest);
                assertNotNull(merchantResponse);
                verify(userCreationService).updateUserOtpStatusInKeycloak("kc-user-123", true);
                verify(merchantDetailsRepository).save(any(MerchantDetails.class));
        }

        @Test
        void testIsOtpRequiredValidation() {
                ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
                Validator validator = factory.getValidator();

                // 1. MerchantInfo with null isOtpRequired
                MerchantInfo nullOtpInfo = MerchantInfo.builder()
                                .name("Merchant1")
                                .contactName("Contact")
                                .email("test@yopmail.com")
                                .phone("1234567890")
                                .merchantGivenId("123456789012345")
                                .maxDeviceCount("10")
                                .maxRkiCount("10")
                                .isOtpRequired(null)
                                .build();
                Set<ConstraintViolation<MerchantInfo>> violations1 = validator.validate(nullOtpInfo);
                assertTrue(violations1.stream().anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 2. MerchantInfo with blank isOtpRequired
                nullOtpInfo.setIsOtpRequired("   ");
                Set<ConstraintViolation<MerchantInfo>> violations2 = validator.validate(nullOtpInfo);
                assertTrue(violations2.stream().anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 3. MerchantInfo with invalid isOtpRequired string
                nullOtpInfo.setIsOtpRequired("invalid_val");
                Set<ConstraintViolation<MerchantInfo>> violations3 = validator.validate(nullOtpInfo);
                assertTrue(violations3.stream().anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 4. MerchantInfo with valid "true" and "false"
                nullOtpInfo.setIsOtpRequired("true");
                Set<ConstraintViolation<MerchantInfo>> violations4 = validator.validate(nullOtpInfo);
                assertFalse(violations4.stream().anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                nullOtpInfo.setIsOtpRequired("false");
                Set<ConstraintViolation<MerchantInfo>> violations5 = validator.validate(nullOtpInfo);
                assertFalse(violations5.stream().anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 5. MerchantUpdateRequest with invalid isOtpRequired
                MerchantUpdateRequest updateRequest = getMerchantUpdateRequest();
                updateRequest.setIsOtpRequired("not_a_boolean");
                Set<ConstraintViolation<MerchantUpdateRequest>> updateViolations = validator.validate(updateRequest);
                assertTrue(updateViolations.stream()
                                .anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 6. MerchantUpdateRequest with valid isOtpRequired
                updateRequest.setIsOtpRequired("true");
                Set<ConstraintViolation<MerchantUpdateRequest>> validUpdateViolations = validator
                                .validate(updateRequest);
                assertFalse(validUpdateViolations.stream()
                                .anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 7. BulkMerchantInfo with null isOtpRequired
                BulkMerchantInfo bulkInfo = BulkMerchantInfo.builder()
                                .name("BulkMerchant1")
                                .contactName("Contact")
                                .email("bulk@test.com")
                                .phone("1234567890")
                                .rowNo("1")
                                .merchantGivenId("123456789012345")
                                .maxDeviceCount("10")
                                .maxRkiCount("10")
                                .isOtpRequired(null)
                                .build();
                Set<ConstraintViolation<BulkMerchantInfo>> bulkViolations1 = validator.validate(bulkInfo);
                assertTrue(bulkViolations1.stream()
                                .anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 8. BulkMerchantInfo with invalid isOtpRequired
                bulkInfo.setIsOtpRequired("invalid");
                Set<ConstraintViolation<BulkMerchantInfo>> bulkViolations2 = validator.validate(bulkInfo);
                assertTrue(bulkViolations2.stream()
                                .anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));

                // 9. BulkMerchantInfo with valid "true"
                bulkInfo.setIsOtpRequired("true");
                Set<ConstraintViolation<BulkMerchantInfo>> bulkViolations3 = validator.validate(bulkInfo);
                assertFalse(bulkViolations3.stream()
                                .anyMatch(v -> v.getPropertyPath().toString().equals("isOtpRequired")));
        }

        @Test
        void updateMerchantWithInvalidMerchantId() {
                MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.empty());
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.updateMerchant(merchantUpdateRequest));
                assertEquals(INVALID_MERCHANT_ID, exception.getCode(), "TMS-7009");
        }

        @Test
        void deleteMerchantWithSuccess() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(MerchantDetails.builder().id(UUID.randomUUID()).build());
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                MerchantResponse merchantResponse = merchantService.delete(merchantRequest);
                assertNotNull(merchantResponse);
                verify(merchantDetailsRepository).save(any(MerchantDetails.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void deleteMerchantWithInvalidMerchantId() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.empty());
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.delete(merchantRequest));
                assertEquals(INVALID_MERCHANT_ID, exception.getCode(), "TMS-7009");
        }

        @Test
        void deleteMerchantWhenMerchantHasAssociateDevicesActive() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(deviceDetailsRepository.findAllByMerchantId(any(UUID.class)))
                                .thenReturn(Optional.of(List.of(getDeviceDetails())));

                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.delete(merchantRequest));
                assertEquals(MERCHANT_DEVICE_CAN_NOT_DELETED, exception.getCode(), "TMS-7015");
        }

        @Test
        void deleteMerchantWhenMerchantHasAssociateStoresActive() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(maxRkiCountRequestRepository
                                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(deviceDetailsRepository.findAllByMerchantId(any(UUID.class)))
                                .thenReturn(Optional.empty());

                when(storeDetailsRepository.findByMerchantId(any(UUID.class)))
                                .thenReturn(Optional.of(List.of(StoreDetails.builder().isDeleted(false).build())));

                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.delete(merchantRequest));
                assertEquals(MERCHANT_STORE_CAN_NOT_DELETED, exception.getCode(), "TMS-7023");
        }

        @Test
        void deleteMerchantWhenHasPendingDeviceCountRequest() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.of(new MaxDeviceCountRequestDetails()));

                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.delete(merchantRequest));
                assertEquals(MERCHANT_HAS_PENDING_REQUEST, exception.getCode(), "TMS-9056");
        }

        @Test
        void deleteMerchantWhenHasPendingRkiCountRequest() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(maxRkiCountRequestRepository
                                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.of(new MaxRkiCountRequestDetails()));

                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.delete(merchantRequest));
                assertEquals(MERCHANT_HAS_RKI_PENDING_REQUEST, exception.getCode(), "TMS-9060");
        }

        @Test
        void deleteMerchantWithUserIdDeletesKeycloakUser() {
                CommonDeleteRequest merchantRequest = getCommonDeleteRequest();
                prepareMockJwt();
                MerchantDetails merchantDetails = MerchantDetails.builder()
                                .id(UUID.randomUUID())
                                .userId("keycloak-user-123")
                                .build();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(maxDeviceCountRequestRepository
                                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(maxRkiCountRequestRepository
                                .findByModuleIdAndMaxRkiCountRequestStatusAndIsDeletedFalse(any(), any()))
                                .thenReturn(Optional.empty());
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(merchantDetails);

                MerchantResponse merchantResponse = merchantService.delete(merchantRequest);
                assertNotNull(merchantResponse);
                verify(userCreationService).deleteKeycloakUser("keycloak-user-123");
                verify(merchantDetailsRepository).save(any(MerchantDetails.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void getMerchantWithSuccess() {
                MerchantGetRequest merchantGetRequest = new MerchantGetRequest();
                merchantGetRequest.setGtmsCommonRequest(getGtmsCommonRequest());
                merchantGetRequest.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
                MerchantResponse response = merchantService.getMerchant(merchantGetRequest);
                assertNotNull(response);
        }

        @Test
        void getMerchantWithInvalidMerchant() {
                MerchantGetRequest merchantGetRequest = new MerchantGetRequest();
                merchantGetRequest.setGtmsCommonRequest(getGtmsCommonRequest());
                merchantGetRequest.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.empty());
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.getMerchant(merchantGetRequest));
                assertEquals(INVALID_MERCHANT_ID, exception.getCode(), "TMS-7009");
        }

        @Test
        void getAllMerchantWithSuccess() {
                MerchantGetAllRequest merchantRequest = new MerchantGetAllRequest();
                merchantRequest.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(merchantDetailsRepository.findAllByIsDeletedFalse())
                                .thenReturn(List.of(MerchantDetails.builder().id(UUID.randomUUID())
                                                .updatedTs(Timestamp.from(Instant.now())).build()));
                MerchantResponse response = merchantService.getAllMerchants(merchantRequest);
                assertNotNull(response);
        }

        @Test
        void testProcessBulkMerchantCreation() {
                BulkMerchantRequest request = getBulkMerchantRequest();
                BulkJobStatus mockStatus = BulkJobStatus.builder().jobId("test-job-id").build();
                when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
                when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), anyString()))
                                .thenReturn(new BulkJobStatusResponse());

                BulkJobStatusResponse response = merchantService.processBulkMerchantCreation(request);
                assertNotNull(response);
                verify(bulkJobService).createJob(BulkJobType.MERCHANT, request.getBulkMerchantInfoList().size());
                verify(bulkJobService).prepareBulkJobStatusResponse(any(), any(), anyString());
        }

        @Test
        void createBulkMerchantWithSuccess() {
                String jobId = "test-job-id";
                prepareMockJwt();
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                MerchantDetails savedMerchant = getMerchantDetails();
                savedMerchant.setId(UUID.fromString("c0a8012e-9ff5-1b18-819f-f5736c230032"));
                when(merchantDetailsRepository.saveAll(any()))
                                .thenReturn(List.of(savedMerchant));

                UserCreationResult userCreationResult = UserCreationResult.builder()
                                .successfulUsers(getUserDataRequestList())
                                .failedUsers(java.util.Collections.emptyList())
                                .build();
                when(userCreationService.createUsersInKeycloak(any(), any())).thenReturn(Mono.just(userCreationResult));
                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
                        mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList()))
                                        .thenReturn(getUserDataRequestList());
                        mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any()))
                                        .thenReturn(savedMerchant);
                        mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any())).thenReturn(null);
                        mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), any()))
                                        .thenReturn(new AuditDetails());
                        merchantService.bulkMerchantCreation(jobId, getBulkMerchantRequest());
                        verify(merchantDetailsRepository, times(2)).saveAll(anyList());
                        verify(bulkJobService).markSuccess(anyString(), anyInt());
                        verify(bulkJobService).markCompleted(anyString(), any());
                }
        }

        @Test
        void testBulkMerchantCreationWithDuplicateInDB() {
                String jobId = "test-job-id";
                prepareMockJwt();
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.TRUE);

                merchantService.bulkMerchantCreation(jobId, getBulkMerchantRequest());
                verify(bulkJobService).markFailed(anyString(), anyInt());
                verify(bulkJobService).markCompleted(anyString(), any());
                verify(merchantDetailsRepository, never()).saveAll(anyList());
        }

        @Test
        void testBulkMerchantCreationWithFailedUsers() {
                String jobId = "test-job-failed-users";
                prepareMockJwt();
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);

                MerchantDetails savedMerchant = getMerchantDetails();
                when(merchantDetailsRepository.saveAll(anyList())).thenReturn(List.of(savedMerchant));

                UserDataRequest failedUser = new UserDataRequest();
                failedUser.setUsername(getBulkMerchantRequest().getBulkMerchantInfoList().getFirst().getName());
                failedUser.setFailedReason("Username already exists in Keycloak");

                UserCreationResult resultWithFailed = UserCreationResult.builder()
                                .successfulUsers(List.of())
                                .failedUsers(List.of(failedUser))
                                .build();
                when(userCreationService.createUsersInKeycloak(any(), any())).thenReturn(Mono.just(resultWithFailed));

                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
                        mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList()))
                                        .thenReturn(getUserDataRequestList());
                        mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any()))
                                        .thenReturn(savedMerchant);

                        merchantService.bulkMerchantCreation(jobId, getBulkMerchantRequest());
                        verify(merchantDetailsRepository).deleteAll(anyList());
                        verify(bulkJobService).markFailed(anyString(), anyInt());
                        verify(bulkJobService).markCompleted(anyString(), any());
                }
        }

        @Test
        void testBulkMerchantCreationWithKeycloakNull() {
                String jobId = "test-job-keycloak-null";
                prepareMockJwt();
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);

                MerchantDetails savedMerchant = getMerchantDetails();
                when(merchantDetailsRepository.saveAll(anyList())).thenReturn(List.of(savedMerchant));
                when(userCreationService.createUsersInKeycloak(any(), any())).thenReturn(Mono.empty());

                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
                        mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList()))
                                        .thenReturn(getUserDataRequestList());
                        mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any()))
                                        .thenReturn(savedMerchant);

                        merchantService.bulkMerchantCreation(jobId, getBulkMerchantRequest());
                        verify(merchantDetailsRepository).deleteAll(anyList());
                        verify(bulkJobService).markCompleted(anyString(), any());
                }
        }

        @Test
        void testBulkMerchantCreationWithBatchException() {
                String jobId = "test-job-batch-ex";
                prepareMockJwt();
                when(merchantDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(Boolean.FALSE);

                MerchantDetails savedMerchant = getMerchantDetails();
                when(merchantDetailsRepository.saveAll(anyList())).thenThrow(new RuntimeException("DB error"));

                try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
                        mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
                        mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any()))
                                        .thenReturn(savedMerchant);

                        merchantService.bulkMerchantCreation(jobId, getBulkMerchantRequest());
                        verify(bulkJobService).markFailed(anyString(), anyInt());
                        verify(bulkJobService).markCompleted(anyString(), any());
                }
        }

        @Test
        void testUpdateMerchantWithStatusInactiveDisablesKeycloakUser() {
                MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
                merchantUpdateRequest.setMerchantStatus(StatusType.INACTIVE);
                prepareMockJwt();
                MerchantDetails details = MerchantDetails.builder()
                                .id(UUID.randomUUID())
                                .userId("keycloak-user-789")
                                .status(StatusType.ACTIVE)
                                .build();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(details));
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(details);

                MerchantResponse response = merchantService.updateMerchant(merchantUpdateRequest);
                assertNotNull(response);
                verify(userCreationService, times(1)).updateUserEnableStatusInKeycloak("keycloak-user-789", false);
        }

        @Test
        void testUpdateMerchantWithStatusActiveEnablesKeycloakUser() {
                MerchantUpdateRequest merchantUpdateRequest = getMerchantUpdateRequest();
                merchantUpdateRequest.setMerchantStatus(StatusType.ACTIVE);
                prepareMockJwt();
                MerchantDetails details = MerchantDetails.builder()
                                .id(UUID.randomUUID())
                                .userId("keycloak-user-789")
                                .status(StatusType.INACTIVE)
                                .build();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(UUID.class), anyBoolean()))
                                .thenReturn(Optional.of(details));
                when(merchantDetailsRepository.save(any()))
                                .thenReturn(details);

                MerchantResponse response = merchantService.updateMerchant(merchantUpdateRequest);
                assertNotNull(response);
                verify(userCreationService, times(1)).updateUserEnableStatusInKeycloak("keycloak-user-789", true);
        }

        @Test
        void testUpdateMerchantStatusInactiveDisablesKeycloakUser() {
                UpdateMerchantStatusRequest request = getUpdateMerchantStatusRequest();
                request.setIsActive("false");
                request.setApiInContext(getApiInContext());
                prepareMockJwt();
                MerchantDetails details = MerchantDetails.builder()
                                .id(UUID.randomUUID())
                                .userId("keycloak-user-555")
                                .status(StatusType.ACTIVE)
                                .build();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(details));
                when(deviceDetailsRepository.findAllByMerchantId(any())).thenReturn(Optional.of(List.of()));

                MerchantResponse response = merchantService.updateMerchantStatusActiveOrInActive(request);
                assertNotNull(response);
                verify(userCreationService, times(1)).updateUserEnableStatusInKeycloak("keycloak-user-555", false);
        }

        @Test
        void testUpdateMerchantStatusActiveOrInActive() {
                UpdateMerchantStatusRequest request = getUpdateMerchantStatusRequest();
                request.setApiInContext(getApiInContext());
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getMerchantDetails()));
                when(deviceDetailsRepository.findAllByMerchantId(any()))
                                .thenReturn(Optional.of(List.of(getDeviceDetails())));
                MerchantResponse response = merchantService.updateMerchantStatusActiveOrInActive(request);
                assertNotNull(response);
                verify(merchantDetailsRepository).save(any(MerchantDetails.class));
        }

        @Test
        void testUpdateMerchantStatusActiveOrInActiveThrowsInvalidMerchantId() {
                UpdateMerchantStatusRequest request = getUpdateMerchantStatusRequest();
                request.setApiInContext(getApiInContext());
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                                () -> merchantService.updateMerchantStatusActiveOrInActive(request));
                assertEquals(INVALID_MERCHANT_ID, exception.getCode(), "TMS-7009");
        }

        @Test
        void testUpdateDeviceStatus() {
                when(deviceDetailsRepository.findAllByMerchantId(any()))
                                .thenReturn(Optional.of(List.of(getDeviceDetails())));
                prepareMockJwt();
                doNothing().when(deviceMngService).updateInTxnService(any(), any(), any(), any());
                merchantService.updateDeviceStatus(UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb031f"),
                                StatusType.ACTIVE, getMerchantDetails(), getApiInContext());
                verify(deviceDetailsRepository).saveAll(anyList());
                verify(auditDetailsRepository).saveAll(anyList());
        }

        @Test
        void testUpdateStoreStatus() {
                when(storeDetailsRepository.findByMerchantId(any()))
                                .thenReturn(Optional.of(List.of(getStoreDetails())));
                prepareMockJwt();
                merchantService.updateStoreStatus(getMerchantDetails().getId(), StatusType.ACTIVE);
                verify(storeDetailsRepository).saveAll(anyList());
                verify(auditDetailsRepository).saveAll(anyList());
        }

        @Test
        void testPushUpdateToAllMerchants() {
                PushUpdateToAllMerchantsRequest request = getPushUpdateToAllMerchantsRequest();
                when(merchantDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMerchantDetails()));
                request.setApiInContext(getApiInContext());
                MerchantResponse response = merchantService.pushUpdateToAllMerchants(request);
                assertNotNull(response);
        }

        @Test
        void testGetAllMerchantWithStores_Unpaginated_Success() {
                GetAllMerchantWithStoresRequest request = new GetAllMerchantWithStoresRequest();
                request.setApiInContext(getApiInContext());
                prepareMockJwt();

                UUID merchantId1 = UUID.randomUUID();
                UUID merchantId2 = UUID.randomUUID();
                MerchantDetails m1 = MerchantDetails.builder()
                                .id(merchantId1)
                                .name("Merchant_1")
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();
                MerchantDetails m2 = MerchantDetails.builder()
                                .id(merchantId2)
                                .name("Merchant_2")
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                StoreDetails s1 = StoreDetails.builder()
                                .id(UUID.randomUUID())
                                .name("Store_1")
                                .merchantId(merchantId1)
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();
                StoreDetails s2 = StoreDetails.builder()
                                .id(UUID.randomUUID())
                                .name("Store_2")
                                .merchantId(merchantId1)
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();
                StoreDetails s3 = StoreDetails.builder()
                                .id(UUID.randomUUID())
                                .name("Store_3")
                                .merchantId(merchantId2)
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                when(merchantDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(m1, m2));
                when(storeDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(s1, s2, s3));

                MerchantResponse response = merchantService.getAllMerchantWithStores(request);
                assertNotNull(response);
                assertNotNull(response.getOutputData());
                @SuppressWarnings("unchecked")
                List<MerchantWithStoresDetails> list = (List<MerchantWithStoresDetails>) response.getOutputData();
                assertEquals(2, list.size());
        }

        @Test
        void testGetAllMerchantWithStores_Paginated_Success() {
                GetAllMerchantWithStoresRequest request = new GetAllMerchantWithStoresRequest();
                request.setApiInContext(getApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);
                prepareMockJwt();

                UUID merchantId = UUID.randomUUID();
                MerchantDetails m1 = MerchantDetails.builder()
                                .id(merchantId)
                                .name("Merchant_1")
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                StoreDetails s1 = StoreDetails.builder()
                                .id(UUID.randomUUID())
                                .name("Store_1")
                                .merchantId(merchantId)
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                Page<MerchantDetails> page = new PageImpl<>(List.of(m1), PageRequest.of(0, 10), 1);

                when(merchantDetailsRepository.findAllByIsDeletedFalse(any(Pageable.class))).thenReturn(page);
                when(storeDetailsRepository.findAllByMerchantIdInAndIsDeletedFalse(any())).thenReturn(List.of(s1));

                MerchantResponse response = merchantService.getAllMerchantWithStores(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(0, response.getPageDetails().getPageNumber());
                assertEquals(10, response.getPageDetails().getPageSize());
                assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testGetAllMerchantWithStores_SpecificMerchantId_Success() {
                UUID merchantId = UUID.randomUUID();
                GetAllMerchantWithStoresRequest request = new GetAllMerchantWithStoresRequest();
                request.setApiInContext(getApiInContext());
                request.setMerchantId(merchantId.toString());
                prepareMockJwt();

                MerchantDetails m1 = MerchantDetails.builder()
                                .id(merchantId)
                                .name("Merchant_1")
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                StoreDetails s1 = StoreDetails.builder()
                                .id(UUID.randomUUID())
                                .name("Store_1")
                                .merchantId(merchantId)
                                .updatedTs(Timestamp.from(Instant.now()))
                                .build();

                when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(m1));
                when(storeDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(merchantId)).thenReturn(List.of(s1));

                MerchantResponse response = merchantService.getAllMerchantWithStores(request);
                assertNotNull(response);
                assertNotNull(response.getOutputData());
                @SuppressWarnings("unchecked")
                List<MerchantWithStoresDetails> list = (List<MerchantWithStoresDetails>) response.getOutputData();
                assertEquals(1, list.size());
                assertEquals(1, list.get(0).getTotalStores());
        }

        @Test
        void testGetAllMerchantWithStores_InvalidMerchantId_ThrowsException() {
                GetAllMerchantWithStoresRequest request = new GetAllMerchantWithStoresRequest();
                request.setApiInContext(getApiInContext());
                request.setMerchantId("invalid-uuid");
                prepareMockJwt();

                assertThrows(CommonValidationException.class, () -> merchantService.getAllMerchantWithStores(request));
        }

        @Test
        void testMerchantRemainingEdgeAndBulkBranches() {
                lenient().when(messages.get(anyString())).thenReturn("msg");
                prepareMockJwtForRoleBasedAccess();

                // 1. delete: deleteKeycloakUser exception catch path
                UUID mid = UUID.randomUUID();
                MerchantDetails m = getMerchantDetails();
                m.setId(mid);
                m.setUserId("kc-u1");
                CommonDeleteRequest delReq = new CommonDeleteRequest();
                delReq.setApiInContext(getApiInContext());
                delReq.setGtmsCommonRequest(new com.ina.common.model.GTMSCommonRequest());
                delReq.getGtmsCommonRequest().setId(mid);
                when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(m));
                when(deviceDetailsRepository.findAllByMerchantId(mid)).thenReturn(Optional.of(List.of()));
                when(storeDetailsRepository.findByMerchantId(mid)).thenReturn(Optional.of(List.of()));

                doThrow(new RuntimeException("kc err")).when(userCreationService).deleteKeycloakUser("kc-u1");
                assertNotNull(merchantService.delete(delReq));

                // 2. getAllMerchants merchant-role + getAllMerchantWithStores merchant-mismatch, empty page, ASC sort
                m.setName("test-merchant-name");
                prepareMockJwtForMerchant(mid);
                MerchantGetAllRequest getAllMReq = new MerchantGetAllRequest();
                getAllMReq.setApiInContext(getApiInContext());
                assertEquals(1, ((List<?>) merchantService.getAllMerchants(getAllMReq).getOutputData()).size());

                GetAllMerchantWithStoresRequest mismatchReq = new GetAllMerchantWithStoresRequest();
                mismatchReq.setApiInContext(getApiInContext());
                mismatchReq.setMerchantId(UUID.randomUUID().toString());
                assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                        () -> merchantService.getAllMerchantWithStores(mismatchReq)).getCode());

                prepareMockJwtForRoleBasedAccess();
                GetAllMerchantWithStoresRequest emptyPageReq = new GetAllMerchantWithStoresRequest();
                emptyPageReq.setApiInContext(getApiInContext());
                emptyPageReq.setPageNumber(0);
                emptyPageReq.setPageSize(10);
                when(merchantDetailsRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                        .thenReturn(new PageImpl<>(java.util.Collections.emptyList(), PageRequest.of(0, 10), 0));
                assertTrue(((List<?>) merchantService.getAllMerchantWithStores(emptyPageReq).getOutputData()).isEmpty());

                GetAllMerchantWithStoresRequest ascReq = new GetAllMerchantWithStoresRequest();
                ascReq.setApiInContext(getApiInContext());
                ascReq.setSortDirection("ASC");
                when(merchantDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(m));
                when(storeDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of());
                assertEquals(1, ((List<?>) merchantService.getAllMerchantWithStores(ascReq).getOutputData()).size());

                // 3. bulkMerchantCreation duplicate rows/name/givenId, DB dup & exception, parse failure, outer catch
                BulkMerchantRequest bulkMReq = getBulkMerchantRequest();
                BulkMerchantInfo dupRow = BulkMerchantInfo.builder().rowNo("1").name("Merch A").merchantGivenId("MG1")
                        .phone("9876543210").email("a@x.com").maxDeviceCount("5").maxRkiCount("5").isOtpRequired("true").build();
                BulkMerchantInfo dupName = BulkMerchantInfo.builder().rowNo("1").name("Merch A").merchantGivenId("MG1")
                        .phone("9876543210").email("b@x.com").maxDeviceCount("5").maxRkiCount("5").isOtpRequired("false").build();
                BulkMerchantInfo dbName = BulkMerchantInfo.builder().rowNo("2").name("ExistingName").merchantGivenId("MG2")
                        .phone("9876543210").email("c@x.com").maxDeviceCount("5").maxRkiCount("5").build();
                BulkMerchantInfo dbGiven = BulkMerchantInfo.builder().rowNo("3").name("FreshName").merchantGivenId("ExistingMG")
                        .phone("9876543210").email("d@x.com").maxDeviceCount("5").maxRkiCount("5").build();
                BulkMerchantInfo dbThrows = BulkMerchantInfo.builder().rowNo("4").name("ErrName").merchantGivenId("ErrMG")
                        .phone("9876543210").email("e@x.com").maxDeviceCount("5").maxRkiCount("5").build();
                BulkMerchantInfo badNum = BulkMerchantInfo.builder().rowNo("5").name("BadNum").merchantGivenId("BN1")
                        .phone("9876543210").email("f@x.com").maxDeviceCount("not-int").maxRkiCount("5").build();
                bulkMReq.setBulkMerchantInfoList(List.of(dupRow, dupName, dbName, dbGiven, dbThrows, badNum));

                lenient().when(merchantDetailsRepository.existsByNameAndIsDeleted("ExistingName", false)).thenReturn(true);
                lenient().when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted("ExistingMG", false)).thenReturn(true);
                lenient().when(merchantDetailsRepository.existsByNameAndIsDeleted("ErrName", false)).thenThrow(new RuntimeException("db err"));
                merchantService.bulkMerchantCreation("job-bm-1", bulkMReq);
                verify(bulkJobService).markFailed(eq("job-bm-1"), anyInt());
                verify(bulkJobService).markCompleted(eq("job-bm-1"), any());

                bulkMReq.setBulkMerchantInfoList(null);
                merchantService.bulkMerchantCreation("job-bm-null", bulkMReq);
                verify(bulkJobService).markCompleted(eq("job-bm-null"), any());

                // 4. updateMerchantStatusActiveOrInActive with status == null (uses isActive)
                UpdateMerchantStatusRequest updStatReq = getUpdateMerchantStatusRequest();
                updStatReq.setApiInContext(getApiInContext());
                updStatReq.setStatus(null);
                updStatReq.setIsActive("false");
                updStatReq.getGtmsCommonRequest().setId(mid);
                when(merchantDetailsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
                doAnswer(inv -> { ((Runnable) inv.getArgument(0)).run(); return null; })
                        .when(executorService).submit(any(Runnable.class));
                when(deviceDetailsRepository.findAllByMerchantId(mid)).thenReturn(Optional.of(List.of(getDeviceDetails())));
                when(storeDetailsRepository.findByMerchantId(mid)).thenReturn(Optional.of(List.of(getStoreDetails())));
                assertNotNull(merchantService.updateMerchantStatusActiveOrInActive(updStatReq));

                // Executor exception catch + getAllMerchantWithStores specific merchantId paginated & not found
                when(deviceDetailsRepository.findAllByMerchantId(mid)).thenThrow(new RuntimeException("async boom"));
                assertNotNull(merchantService.updateMerchantStatusActiveOrInActive(updStatReq));

                GetAllMerchantWithStoresRequest byIdPaged = new GetAllMerchantWithStoresRequest();
                byIdPaged.setApiInContext(getApiInContext());
                byIdPaged.setMerchantId(mid.toString());
                byIdPaged.setIsPaginationRequired(true);
                byIdPaged.setPageSize(null);
                when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(m));
                when(storeDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(mid)).thenReturn(List.of(getStoreDetails()));
                assertEquals(1, ((List<?>) merchantService.getAllMerchantWithStores(byIdPaged).getOutputData()).size());

                UUID badMid = UUID.randomUUID();
                byIdPaged.setMerchantId(badMid.toString());
                when(merchantDetailsRepository.findByIdAndIsDeleted(badMid, false)).thenReturn(Optional.empty());
                assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                        () -> merchantService.getAllMerchantWithStores(byIdPaged)).getCode());

                // bulkMerchantCreation: insert batch + partial userCreationResult failures + delete cleanup failure
                BulkMerchantRequest okBulk = getBulkMerchantRequest();
                BulkMerchantInfo okInfo = BulkMerchantInfo.builder().rowNo("10").contactName("Contact A").name("BatchMerch").merchantGivenId("123456789012345")
                        .phone("9876543210").email("bm@x.com").maxDeviceCount("5").maxRkiCount("5").isOtpRequired("true").build();
                BulkMerchantInfo failInfo = BulkMerchantInfo.builder().rowNo("11").contactName("Contact B").name("FailKcMerch").merchantGivenId("123456789012346")
                        .phone("9876543210").email("fm@x.com").maxDeviceCount("5").maxRkiCount("5").isOtpRequired("false").build();
                okBulk.setBulkMerchantInfoList(List.of(okInfo, failInfo));

                MerchantDetails mOk = getMerchantDetails();
                mOk.setId(UUID.randomUUID());
                mOk.setName("BatchMerch");
                MerchantDetails mFail = getMerchantDetails();
                mFail.setId(UUID.randomUUID());
                mFail.setName("FailKcMerch");
                mFail.setUserId(null);
                when(merchantDetailsRepository.saveAll(anyList())).thenReturn(List.of(mOk, mFail));

                com.ina.gtms.keyauth.model.UserDataRequest uOk = new com.ina.gtms.keyauth.model.UserDataRequest();
                uOk.setMid(mOk.getId().toString());
                uOk.setUserId("kc-ok");
                com.ina.gtms.keyauth.model.UserDataRequest uFail = new com.ina.gtms.keyauth.model.UserDataRequest();
                uFail.setUsername("FailKcMerch");
                uFail.setFailedReason("exists");
                com.ina.gtms.keyauth.model.UserCreationResult res = new com.ina.gtms.keyauth.model.UserCreationResult();
                res.setSuccessfulUsers(List.of(uOk));
                res.setFailedUsers(List.of(uFail));
                when(userCreationService.createUsersInKeycloak(anyList(), any()))
                        .thenReturn(reactor.core.publisher.Mono.just(res));
                doThrow(new RuntimeException("cleanup err")).when(merchantDetailsRepository).deleteAll(anyList());
                merchantService.bulkMerchantCreation("job-bm-part", okBulk);
                verify(bulkJobService).markSuccess(eq("job-bm-part"), anyInt());

                // pushUpdateToAllMerchants executor loop
                PushUpdateToAllMerchantsRequest pushReq = new PushUpdateToAllMerchantsRequest();
                pushReq.setApiInContext(getApiInContext());
                pushReq.setValidFromDate("2099-01-01-00-00");
                pushReq.setValidUpToDate("2100-01-01-00-00");
                pushReq.setSubject("Sub");
                when(merchantDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(mOk));
                org.springframework.test.util.ReflectionTestUtils.setField(merchantService, "emailService", mock(EmailService.class));
                assertNotNull(merchantService.pushUpdateToAllMerchants(pushReq));

                // 5. DB duplicate merchantGivenId (540-541), saveAll batch catch & cleanup (607-647), MERCHANT mismatching id (394-396)
                BulkMerchantRequest dbDupGivenReq = getBulkMerchantRequest();
                BulkMerchantInfo givenDupInfo = BulkMerchantInfo.builder().rowNo("12").contactName("Contact C")
                        .name("UniqueMName").merchantGivenId("999999999999999")
                        .phone("9876543210").email("c@x.com").maxDeviceCount("5").maxRkiCount("5").isOtpRequired("true").build();
                dbDupGivenReq.setBulkMerchantInfoList(List.of(givenDupInfo));
                when(merchantDetailsRepository.existsByNameAndIsDeleted("UniqueMName", false)).thenReturn(false);
                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted("999999999999999", false)).thenReturn(true);
                merchantService.bulkMerchantCreation("job-bm-gdup", dbDupGivenReq);
                verify(bulkJobService).markFailed("job-bm-gdup", 1);

                when(merchantDetailsRepository.existsByMerchantGivenIdAndIsDeleted("999999999999999", false)).thenReturn(false);
                MerchantDetails savedForCleanup = getMerchantDetails();
                savedForCleanup.setId(UUID.randomUUID());
                when(merchantDetailsRepository.saveAll(anyList())).thenReturn(List.of(savedForCleanup));
                when(userCreationService.createUsersInKeycloak(anyList(), any()))
                        .thenThrow(new RuntimeException("kc sync fail"));
                merchantService.bulkMerchantCreation("job-bm-saveerr", dbDupGivenReq);
                verify(bulkJobService).markFailed("job-bm-saveerr", 1);

                prepareMockJwtForMerchant(mid);
                when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(m));
                GetAllMerchantWithStoresRequest mismatchIdReq = new GetAllMerchantWithStoresRequest();
                mismatchIdReq.setApiInContext(getApiInContext());
                mismatchIdReq.setMerchantId(UUID.randomUUID().toString());
                assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                        () -> merchantService.getAllMerchantWithStores(mismatchIdReq)).getCode());
                org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
}