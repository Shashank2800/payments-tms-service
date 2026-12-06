package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.ScheduledParameterDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedule.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.ina.gtms.model.common.PaginationRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getStoreDetails;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import java.util.concurrent.Executor;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.AssertionErrors.assertEquals;
import static org.springframework.test.util.AssertionErrors.assertNotNull;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class ScheduledParameterMngServiceTest {

        @InjectMocks
        ScheduledParameterMngService scheduledParameterMngService;

        @Mock
        ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

        @Mock
        MerchantDetailsRepository merchantDetailsRepository;

        @Mock
        StoreDetailsRepository storeDetailsRepository;

        @Mock
        SecurityContext securityContext;

        @Mock
        Authentication authentication;

        @Mock
        AuditDetailsRepository auditDetailsRepository;

        @Mock
        private InaPayMessages messages;

        @Mock
        private DeviceDetailsRepository deviceDetailsRepository;

        @Mock
        Jwt jwt;

        @Mock
        private BulkJobService bulkJobService;

        @Mock
        private Executor bulkExecutor;

        @Test
        void testCreateScheduleParameter() {
                prepareMockJwt();
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.setApiInContext(createApiInContext());
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository.saveAll(any())).thenReturn(List.of(details));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .createScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testCreateScheduleParameterWithInvalidDevice() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.setApiInContext(createApiInContext());
                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .createScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testCreateScheduleParameterWithInvalidStoreId() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.setApiInContext(createApiInContext());
                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(INVALID_STORE_ID, thrown.getCode(), INVALID_STORE_ID);
        }

        @Test
        void testCreateScheduleParameterWhenStoreIsNotAssociatedWithMerchant() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.setApiInContext(createApiInContext());
                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                StoreDetails storeDetails = getStoreDetails();
                storeDetails.setMerchantId(UUID.randomUUID());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest));
                Assertions.assertNotNull(exception);
                Assertions.assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, exception.getCode());
        }

        @Test
        void testCreateScheduleParameterWithInvalidMerchantId() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.setApiInContext(createApiInContext());

                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(INVALID_MERCHANT_ID, thrown.getCode(), INVALID_MERCHANT_ID);
        }

        @Test
        void testCreateScheduleParameterWithInvalidEqualDatesInRequest() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                ScheduledParameterInfo scheduledParameterInfo = new ScheduledParameterInfo();
                scheduledParameterInfo.setValidFrom("2025-10-01-10-00");
                scheduledParameterInfo.setValidUpTo("2025-10-01-10-00");
                scheduledParameterInfo.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterRequest.setScheduledParameterInfo(scheduledParameterInfo);
                scheduledParameterRequest.setApiInContext(createApiInContext());

                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, thrown.getCode(),
                                INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES);
        }

        @Test
        void testCreateDuplicateScheduleParameterInfo() {
                UUID storeId = UUID.randomUUID();
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.getScheduledParameterInfo().setStoreId(String.valueOf(storeId));
                scheduledParameterRequest.setApiInContext(createApiInContext());
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStoreId(storeId);
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                MerchantDetails merchantDetails = new MerchantDetails();
                prepareMockJwtForRoleBasedAccess();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .createScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testDateValidateIsFromDateFuture() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.getScheduledParameterInfo().setValidUpTo("2023-10-01-10-00");
                scheduledParameterRequest.setApiInContext(createApiInContext());
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(INVALID_VALID_UP_TO_DATE, thrown.getCode(), INVALID_VALID_UP_TO_DATE);
        }

        @Test
        void testDateValidateIsToValidFromDate() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                scheduledParameterRequest.getScheduledParameterInfo().setValidFrom("2023-10-01-10-00");
                scheduledParameterRequest.setApiInContext(createApiInContext());
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(INVALID_VALID_FROM_DATE, thrown.getCode(), INVALID_VALID_FROM_DATE);
        }

        @Test
        void testDateValidateAfter() {
                CreateScheduledParameterRequest scheduledParameterRequest = new CreateScheduledParameterRequest();
                scheduledParameterRequest.setScheduledParameterInfo(createScheduledParameterInfo());
                DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
                scheduledParameterRequest.getScheduledParameterInfo()
                                .setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduledParameterRequest.setApiInContext(createApiInContext());
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.createScheduleParameter(scheduledParameterRequest);
                });
                assertEquals(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, thrown.getCode(),
                                VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE);
        }

        @Test
        void testUpdateScheduleParameterInvalidSchedule() {
                ScheduledParameterRequest scheduledParameterRequest = getScheduledParameterRequest();
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.updateScheduleParameter(scheduledParameterRequest);
                });

                assertEquals(INVALID_SCHEDULE_PARAMETER_ID, thrown.getCode(), INVALID_SCHEDULE_PARAMETER_ID);
        }

        @Test
        void testUpdateScheduleParameterWithDuplicateParameterInfo() {
                ScheduledParameterRequest scheduledParameterRequest = getScheduledParameterRequest();
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterDetails.setParameterInfo("info");
                scheduledParameterDetails.setIsDeleted(Boolean.FALSE);
                scheduledParameterDetails.setValidFrom(scheduledParameterRequest.getValidFrom());
                prepareMockJwtForRoleBasedAccess();
                when(scheduledParameterDetailsRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(scheduledParameterDetails));
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.updateScheduleParameter(scheduledParameterRequest);
                });

                assertEquals(NO_CHANGE_IN_PARAMETER_INFO, thrown.getCode(), NO_CHANGE_IN_PARAMETER_INFO);
        }

        @Test
        void testUpdateScheduleParameter() {
                prepareMockJwt();
                ScheduledParameterRequest scheduledParameterRequest = getScheduledParameterRequest();
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterDetails.setParameterInfo("parameter");
                scheduledParameterDetails.setIsDeleted(Boolean.FALSE);
                scheduledParameterDetails.setValidFrom(scheduledParameterRequest.getValidFrom());
                when(scheduledParameterDetailsRepository.save(any())).thenReturn(scheduledParameterDetails);
                when(auditDetailsRepository.save(any())).thenReturn(new AuditDetails());
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository
                                .findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(scheduledParameterDetails));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .updateScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);

        }

        @Test
        void testDeleteScheduleParameter() {
                prepareMockJwt();
                DeleteScheduledParameterRequest scheduledParameterRequest = getDeleteScheduledParameterRequest();
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterDetails.setParameterInfo("parameter");
                scheduledParameterDetails.setIsDeleted(Boolean.FALSE);
                when(scheduledParameterDetailsRepository
                                .findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(scheduledParameterDetails));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .deleteScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);

        }

        @Test
        void testSelectScheduleParameterInvalidSchedule() {
                GetScheduledParameterRequest scheduledParameterRequest = new GetScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.selectScheduleParameter(scheduledParameterRequest);
                });

                assertEquals(INVALID_SCHEDULE_PARAMETER_ID, thrown.getCode(), INVALID_SCHEDULE_PARAMETER_ID);
        }

        @Test
        void testSelectScheduleParameterIsDeleted() {
                GetScheduledParameterRequest scheduledParameterRequest = new GetScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterDetails.setIsDeleted(Boolean.TRUE);
                when(scheduledParameterDetailsRepository
                                .findById(any())).thenReturn(Optional.of(scheduledParameterDetails));
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.selectScheduleParameter(scheduledParameterRequest);
                });

                assertEquals(INVALID_SCHEDULE_PARAMETER_ID, thrown.getCode(), INVALID_SCHEDULE_PARAMETER_ID);
        }

        @Test
        void testSelectScheduleParameter() {
                GetScheduledParameterRequest scheduledParameterRequest = new GetScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                ScheduledParameterDetails scheduledParameterDetails = new ScheduledParameterDetails();
                scheduledParameterDetails.setStatus(ScheduleStatus.ACTIVE);
                scheduledParameterDetails.setParameterInfo("parameter");
                scheduledParameterDetails.setIsDeleted(Boolean.FALSE);
                prepareMockJwtForRoleBasedAccess();
                when(scheduledParameterDetailsRepository
                                .findById(any())).thenReturn(Optional.of(scheduledParameterDetails));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .selectScheduleParameter(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testGetAllStoreRelatedParameters() {
                GetStoreAssociatedScheduledParameterRequest scheduledParameterRequest = new GetStoreAssociatedScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                StoreDetails storeDetails = new StoreDetails();
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                when(scheduledParameterDetailsRepository
                                .findByStoreId(any())).thenReturn(Optional.of(List.of(details)));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .getAllStoreRelatedParameters(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testGetAllStoreRelatedParametersWithInvalidStoreId() {
                GetStoreAssociatedScheduledParameterRequest scheduledParameterRequest = new GetStoreAssociatedScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                StoreDetails storeDetails = new StoreDetails();
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                when(scheduledParameterDetailsRepository
                                .findByStoreId(any())).thenReturn(Optional.of(List.of()));
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.getAllStoreRelatedParameters(scheduledParameterRequest);
                });

                assertEquals(STORE_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND, thrown.getCode(),
                                STORE_ASSOCIATED_SCHEDULE_PARAMETER_NOT_FOUND);
        }

        @Test
        void testGetAllStoreRelatedParametersThrowsNotFound() {
                GetStoreAssociatedScheduledParameterRequest scheduledParameterRequest = new GetStoreAssociatedScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.getAllStoreRelatedParameters(scheduledParameterRequest);
                });

                assertEquals(INVALID_STORE_ID, thrown.getCode(), INVALID_STORE_ID);
        }

        @Test
        void testGetAllMerchantRelatedParameters() {
                GetMerchantAssociatedScheduledParameterRequest scheduledParameterRequest = new GetMerchantAssociatedScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(scheduledParameterDetailsRepository
                                .findByMerchantId(any())).thenReturn(Optional.of(List.of(details)));
                prepareMockJwtForRoleBasedAccess();
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .getAllMerchantRelatedParameters(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testGetAllMerchantRelatedParametersWithInvalidMerchantId() {
                GetMerchantAssociatedScheduledParameterRequest scheduledParameterRequest = new GetMerchantAssociatedScheduledParameterRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
                gtmsCommonRequest.setId(UUID.randomUUID());
                scheduledParameterRequest.setGtmsCommonRequest(gtmsCommonRequest);
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.getAllMerchantRelatedParameters(scheduledParameterRequest);
                });

                assertEquals(INVALID_MERCHANT_ID, thrown.getCode(), INVALID_MERCHANT_ID);
        }

        @Test
        void testGetAllScheduleParameters() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(createApiInContext());
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                when(scheduledParameterDetailsRepository
                                .findAll()).thenReturn(List.of(details));
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .getAllScheduleParameters(request);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testGetTerminalParameters() {
                GetBySerialNumberRequest scheduledParameterRequest = new GetBySerialNumberRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                scheduledParameterRequest.setSerialNumber("test-serial-number");
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                when(scheduledParameterDetailsRepository
                                .findBySerialNumberAndIsDeleted(any(), any()))
                                .thenReturn(Optional.of(List.of(details)));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(storeDetailsRepository.findById(any())).thenReturn(Optional.of(createStoreDetails()));
                prepareMockJwtForRoleBasedAccess();
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .getTerminalParameters(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testUpdateAcknowledge() {
                prepareMockJwt();
                CommonScheduleAckRequest scheduledParameterRequest = new CommonScheduleAckRequest();
                scheduledParameterRequest.setApiInContext(createApiInContext());
                scheduledParameterRequest.setSerialNumber("test-serial-number");
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository
                                .findBySerialNumberAndIsDeleted(any(), any()))
                                .thenReturn(Optional.of(List.of(details)));
                when(scheduledParameterDetailsRepository.save(any())).thenReturn(details);
                ScheduledParameterResponse scheduledParameterResponse = scheduledParameterMngService
                                .updateAcknowledge(scheduledParameterRequest);
                assertNotNull(scheduledParameterResponse.getApiOutContext().getMessage(), scheduledParameterResponse);
        }

        @Test
        void testFetchBySerialNumber() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(details)));
                prepareMockJwtForRoleBasedAccess();
                ScheduledParameterResponse response = scheduledParameterMngService.fetchBySerialNumber(request);
                assertNotNull(response.getApiOutContext().getMessage(), response);
        }

        @Test
        void testFetchBySerialNumberThrowsInvalidDeviceDetails() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                prepareMockJwtForRoleBasedAccess();
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.fetchBySerialNumber(request);
                });
                assertEquals(INVALID_DEVICE, thrown.getCode(), INVALID_DEVICE);
        }

        @Test
        void testFetchBySerialNumberThrowsScheduleParametersNotExists() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                prepareMockJwtForRoleBasedAccess();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of()));
                CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class, () -> {
                        scheduledParameterMngService.fetchBySerialNumber(request);
                });
                assertEquals(INVALID_SCHEDULE_SERIAL_NUMBER, thrown.getCode(), INVALID_SCHEDULE_SERIAL_NUMBER);
        }

        void mockSecurity() {
                SecurityContextHolder.setContext(securityContext);
                when(securityContext.getAuthentication()).thenReturn(authentication);
                when(authentication.getPrincipal()).thenReturn(jwt);
                when(jwt.getClaims()).thenReturn(Map.of("sid", "12345678"));
        }

        StoreDetails createStoreDetails() {
                StoreDetails storeDetails = new StoreDetails();
                storeDetails.setIsDeleted(Boolean.FALSE);
                storeDetails.setId(UUID.randomUUID());
                storeDetails.setStatus(StatusType.ACTIVE);
                storeDetails.setCreatedBy("param");
                storeDetails.setName("Relaince");
                storeDetails.setContactName("abhi");
                storeDetails.setContactEmail("abhi@gmail.com");
                return storeDetails;
        }

        ApiInContext createApiInContext() {
                ApiInContext apiInContext = new ApiInContext();
                apiInContext.setInputRefId("123456");
                apiInContext.setTimeStamp("2023-10-01T10:00:00");
                return apiInContext;
        }

        @Test
        void testCreateScheduleParameterBulkJobTriggered() {
                prepareMockJwt();
                CreateScheduledParameterRequest request = new CreateScheduledParameterRequest();
                ScheduledParameterInfo sInfo = createScheduledParameterInfo();
                List<BulkScheduleParameterInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 28; i++) {
                        BulkScheduleParameterInfo info = new BulkScheduleParameterInfo();
                        info.setSerialNumber("SN-" + i);
                        info.setParameterInfo("{\"key\":\"val\"}");
                        list.add(info);
                }
                sInfo.setBulkScheduleParameterInfo(list);
                request.setScheduledParameterInfo(sInfo);
                request.setApiInContext(createApiInContext());

                MerchantDetails merchantDetails = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));

                BulkJobStatus mockStatus = BulkJobStatus.builder()
                                .jobId("mock-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_PARAMETER)
                                .total(28)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_PARAMETER), eq(28))).thenReturn(mockStatus);

                ScheduledParameterResponse response = scheduledParameterMngService.createScheduleParameter(request);
                Assertions.assertNotNull(response);
                Assertions.assertNotNull(response.getBulkJobStatus());
                Assertions.assertEquals("mock-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(eq(BulkJobType.SCHEDULE_PARAMETER), eq(28));
        }

        @Test
        void testBulkScheduleParameterCreationAsyncExecution() {
                prepareMockJwt();
                CreateScheduledParameterRequest request = new CreateScheduledParameterRequest();
                ScheduledParameterInfo sInfo = createScheduledParameterInfo();
                List<BulkScheduleParameterInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 30; i++) {
                        BulkScheduleParameterInfo info = new BulkScheduleParameterInfo();
                        info.setSerialNumber("SN-" + i);
                        info.setParameterInfo("{\"key\":\"val\"}");
                        list.add(info);
                }
                sInfo.setBulkScheduleParameterInfo(list);
                request.setScheduledParameterInfo(sInfo);
                request.setApiInContext(createApiInContext());

                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(java.util.Collections.emptyList());
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledParameterDetailsRepository
                                .findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(any(),
                                                any(), any()))
                                .thenReturn(java.util.Collections.emptyList());
                when(scheduledParameterDetailsRepository.saveAll(any())).thenReturn(java.util.Collections.emptyList());

                scheduledParameterMngService.bulkScheduleParameterCreation("job-test-123", request);

                verify(bulkJobService).markCompleted(eq("job-test-123"), any());
        }

        @Test
        void testGetAllScheduleParametersWithPagination() {
                prepareMockJwt();
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(createApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);
                request.setSortBy("updatedTs");
                request.setSortDirection("DESC");

                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                PageImpl<ScheduledParameterDetails> page = new PageImpl<>(List.of(details), PageRequest.of(0, 10), 1);

                when(scheduledParameterDetailsRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(page);

                ScheduledParameterResponse response = scheduledParameterMngService.getAllScheduleParameters(request);
                Assertions.assertNotNull(response);
                Assertions.assertNotNull(response.getPageDetails());
                Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
                Assertions.assertEquals(10, response.getPageDetails().getPageSize());
                Assertions.assertEquals(1L, response.getPageDetails().getTotalElements());
                Assertions.assertEquals(1, response.getPageDetails().getTotalPages());
        }

        @Test
        void testGetAllStoreRelatedParametersWithPagination() {
                prepareMockJwt();
                GetStoreAssociatedScheduledParameterRequest request = new GetStoreAssociatedScheduledParameterRequest();
                request.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsRequest = new GTMSCommonRequest();
                UUID storeId = UUID.randomUUID();
                gtmsRequest.setId(storeId);
                request.setGtmsCommonRequest(gtmsRequest);
                request.setPageNumber(0);
                request.setPageSize(5);

                StoreDetails store = createStoreDetails();
                when(storeDetailsRepository.findByIdAndIsDeleted(eq(storeId), eq(Boolean.FALSE)))
                                .thenReturn(Optional.of(store));

                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                PageImpl<ScheduledParameterDetails> page = new PageImpl<>(List.of(details), PageRequest.of(0, 5), 1);

                when(scheduledParameterDetailsRepository.findAllByStoreIdAndIsDeletedFalse(eq(storeId),
                                any(Pageable.class)))
                                .thenReturn(page);

                ScheduledParameterResponse response = scheduledParameterMngService
                                .getAllStoreRelatedParameters(request);
                Assertions.assertNotNull(response);
                Assertions.assertNotNull(response.getPageDetails());
                Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
                Assertions.assertEquals(5, response.getPageDetails().getPageSize());
                Assertions.assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testGetAllMerchantRelatedParametersWithPagination() {
                prepareMockJwt();
                GetMerchantAssociatedScheduledParameterRequest request = new GetMerchantAssociatedScheduledParameterRequest();
                request.setApiInContext(createApiInContext());
                GTMSCommonRequest gtmsRequest = new GTMSCommonRequest();
                UUID merchantId = UUID.randomUUID();
                gtmsRequest.setId(merchantId);
                request.setGtmsCommonRequest(gtmsRequest);
                request.setPageNumber(0);
                request.setPageSize(5);

                MerchantDetails merchant = new MerchantDetails();
                when(merchantDetailsRepository.findByIdAndIsDeleted(eq(merchantId), eq(false)))
                                .thenReturn(Optional.of(merchant));

                ScheduledParameterDetails details = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class,
                                createScheduledParameterInfo());
                details.setIsDeleted(false);
                PageImpl<ScheduledParameterDetails> page = new PageImpl<>(List.of(details), PageRequest.of(0, 5), 1);

                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(eq(merchantId),
                                any(Pageable.class)))
                                .thenReturn(page);

                ScheduledParameterResponse response = scheduledParameterMngService
                                .getAllMerchantRelatedParameters(request);
                Assertions.assertNotNull(response);
                Assertions.assertNotNull(response.getPageDetails());
                Assertions.assertEquals(0, response.getPageDetails().getPageNumber());
                Assertions.assertEquals(5, response.getPageDetails().getPageSize());
                Assertions.assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testDeleteScheduleParameterBulkJobAsync() {
                prepareMockJwt();
                DeleteScheduledParameterRequest request = new DeleteScheduledParameterRequest();
                request.setApiInContext(createApiInContext());
                List<BulkIdsInfo> ids = new ArrayList<>();
                for (int i = 0; i < 26; i++) {
                        ids.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
                }
                request.setScheduledParameterIds(ids);

                BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                                .jobId("test-delete-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_PARAMETER)
                                .total(26)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_PARAMETER), eq(26)))
                                .thenReturn(mockJobStatus);

                ScheduledParameterResponse response = scheduledParameterMngService.deleteScheduleParameter(request);
                Assertions.assertNotNull(response);
                Assertions.assertNotNull(response.getBulkJobStatus());
                Assertions.assertEquals("test-delete-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(BulkJobType.SCHEDULE_PARAMETER, 26);
        }

        @Test
        void testBulkScheduleParameterDeletion() {
                prepareMockJwt();
                DeleteScheduledParameterRequest request = new DeleteScheduledParameterRequest();
                request.setApiInContext(createApiInContext());
                request.setEventType(EventType.SCHEDULE);
                request.setEventSubType(EventSubType.DELETE);
                List<BulkIdsInfo> ids = new ArrayList<>();
                UUID id1 = UUID.randomUUID();
                UUID id2 = UUID.randomUUID();
                ids.add(new BulkIdsInfo(id1.toString(), null));
                ids.add(new BulkIdsInfo(id2.toString(), null));
                request.setScheduledParameterIds(ids);

                ScheduledParameterDetails details = new ScheduledParameterDetails();
                details.setId(id1);
                details.setMerchantId(UUID.randomUUID());
                details.setIsDeleted(false);

                when(scheduledParameterDetailsRepository.findByIdAndIsDeletedFalse(id1))
                                .thenReturn(Optional.of(details));
                when(scheduledParameterDetailsRepository.findByIdAndIsDeletedFalse(id2))
                                .thenReturn(Optional.empty());
                when(messages.get(anyString())).thenReturn("Invalid id");

                scheduledParameterMngService.bulkScheduleParameterDeletion("test-job-id", request);

                verify(bulkJobService).markSuccess(eq("test-job-id"), eq(1));
                verify(bulkJobService).markFailed(eq("test-job-id"), eq(1));
                verify(bulkJobService).markCompleted(eq("test-job-id"), any());
        }

        @Test
        void testBulkCreationDeletionAndPaginationEdgeBranches() {
                prepareMockJwt();
                when(messages.get(anyString())).thenReturn("msg");

                // 1. bulkScheduleParameterCreation mixed batch + outer catch
                CreateScheduledParameterRequest createReq = new CreateScheduledParameterRequest();
                createReq.setApiInContext(createApiInContext());
                createReq.setScheduledParameterInfo(createScheduledParameterInfo());
                BulkScheduleParameterInfo preFailed = new BulkScheduleParameterInfo();
                preFailed.setSerialNumber("100001");
                preFailed.setParameterInfo("{\"k\":1}");
                preFailed.setFailedReason("dup");
                BulkScheduleParameterInfo batchHit = new BulkScheduleParameterInfo();
                batchHit.setSerialNumber("100002");
                batchHit.setParameterInfo("{\"k\":1}");
                BulkScheduleParameterInfo singleFallback = new BulkScheduleParameterInfo();
                singleFallback.setSerialNumber("100003");
                singleFallback.setParameterInfo("{\"k\":1}");
                BulkScheduleParameterInfo missing = new BulkScheduleParameterInfo();
                missing.setSerialNumber("100004");
                missing.setParameterInfo("{\"k\":1}");
                createReq.getScheduledParameterInfo().setBulkScheduleParameterInfo(List.of(preFailed, batchHit, singleFallback, missing));

                com.ina.gtms.entity.DeviceDetails dBatch = getDeviceDetails();
                dBatch.setSerialNumber("100002");
                com.ina.gtms.entity.DeviceDetails dSingle = getDeviceDetails();
                dSingle.setSerialNumber("100003");
                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false))).thenReturn(List.of(dBatch));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                                .thenAnswer(inv -> "100003".equals(inv.getArgument(0)) ? dSingle : null);
                when(scheduledParameterDetailsRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

                scheduledParameterMngService.bulkScheduleParameterCreation("job-param-1", createReq);
                verify(bulkJobService).markSuccess("job-param-1", 2);
                verify(bulkJobService).markFailed("job-param-1", 2);
                verify(bulkJobService).markCompleted(eq("job-param-1"), any());

                createReq.getScheduledParameterInfo().setMerchantId("bad-uuid");
                scheduledParameterMngService.bulkScheduleParameterCreation("job-param-err", createReq);
                verify(bulkJobService).markCompleted(eq("job-param-err"), any());

                // 2. bulkScheduleParameterDeletion edge items + outer catch
                DeleteScheduledParameterRequest delReq = new DeleteScheduledParameterRequest();
                delReq.setApiInContext(createApiInContext());
                delReq.setEventType(EventType.SCHEDULE);
                delReq.setEventSubType(EventSubType.DELETE);
                List<BulkIdsInfo> mixed = new ArrayList<>();
                mixed.add(new BulkIdsInfo("x", "pre-fail"));
                mixed.add(new BulkIdsInfo(" ", null));
                mixed.add(new BulkIdsInfo("not-uuid", null));
                delReq.setScheduledParameterIds(mixed);
                scheduledParameterMngService.bulkScheduleParameterDeletion("job-param-del-mix", delReq);
                verify(bulkJobService).markFailed("job-param-del-mix", 3);

                delReq.setScheduledParameterIds(null);
                scheduledParameterMngService.bulkScheduleParameterDeletion("job-param-del-null", delReq);
                verify(bulkJobService).markCompleted(eq("job-param-del-null"), any());

                // 3. Pagination empty page total>0 + merchant role filter
                Pageable pg = PageRequest.of(1, 10);
                var emptyPage = new PageImpl<ScheduledParameterDetails>(java.util.Collections.emptyList(), pg, 4);
                GetStoreAssociatedScheduledParameterRequest storeReq = new GetStoreAssociatedScheduledParameterRequest();
                storeReq.setApiInContext(createApiInContext());
                GTMSCommonRequest storeGtmsReq = new GTMSCommonRequest();
                storeGtmsReq.setId(UUID.randomUUID());
                storeReq.setGtmsCommonRequest(storeGtmsReq);
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(getStoreDetails()));
                when(scheduledParameterDetailsRepository.findAllByStoreIdAndIsDeletedFalse(any(), any())).thenReturn(emptyPage);
                Assertions.assertTrue(((List<?>) scheduledParameterMngService.getAllStoreRelatedParameters(storeReq).getOutputData()).isEmpty());

                GetMerchantAssociatedScheduledParameterRequest merchReq = new GetMerchantAssociatedScheduledParameterRequest();
                merchReq.setApiInContext(createApiInContext());
                GTMSCommonRequest merchGtmsReq = new GTMSCommonRequest();
                merchGtmsReq.setId(UUID.randomUUID());
                merchReq.setGtmsCommonRequest(merchGtmsReq);
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(getMerchantDetails()));
                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(any(), any())).thenReturn(emptyPage);
                Assertions.assertTrue(((List<?>) scheduledParameterMngService.getAllMerchantRelatedParameters(merchReq).getOutputData()).isEmpty());

                PaginationRequest pReq = new PaginationRequest();
                pReq.setApiInContext(createApiInContext());
                when(scheduledParameterDetailsRepository.findAllByIsDeletedFalse(any())).thenReturn(emptyPage);
                Assertions.assertTrue(((List<?>) scheduledParameterMngService.getAllScheduleParameters(pReq).getOutputData()).isEmpty());

                MerchantDetails jwtMerch = getMerchantDetails();
                jwtMerch.setName("test-merchant-name");
                prepareMockJwtForMerchant(jwtMerch.getId());
                when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndIsDeletedFalse(eq(jwtMerch.getId()), any())).thenReturn(null);
                ScheduledParameterDetails spd = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, createScheduledParameterInfo());
                spd.setIsDeleted(false);
                spd.setMerchantId(jwtMerch.getId());
                spd.setUpdatedTs(java.sql.Timestamp.from(java.time.Instant.now()));
                when(scheduledParameterDetailsRepository.findAll()).thenReturn(List.of(spd));
                Assertions.assertEquals(1, ((List<?>) scheduledParameterMngService.getAllScheduleParameters(pReq).getOutputData()).size());

                // 4. processSerialNumberBatch deep branches: ACTIVE+FCM, BLOCK, batch existing hit, single fallback hit
                prepareMockJwtForRoleBasedAccess();
                CreateScheduledParameterRequest activeCreate = new CreateScheduledParameterRequest();
                activeCreate.setApiInContext(createApiInContext());
                activeCreate.setScheduledParameterInfo(createScheduledParameterInfo());
                activeCreate.getScheduledParameterInfo().setStatus(ScheduleStatus.ACTIVE);
                BulkScheduleParameterInfo sOk = new BulkScheduleParameterInfo("200001", "{\"k\":1}", null);
                BulkScheduleParameterInfo sBlk = new BulkScheduleParameterInfo("200002", "{\"k\":1}", null);
                BulkScheduleParameterInfo sExist = new BulkScheduleParameterInfo("200003", "{\"k\":1}", null);
                activeCreate.getScheduledParameterInfo().setBulkScheduleParameterInfo(List.of(sOk, sBlk, sExist));

                com.ina.gtms.entity.DeviceDetails dOk = getDeviceDetails();
                dOk.setSerialNumber("200001");
                dOk.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);
                dOk.setFcmAccessToken("tok-200001");
                com.ina.gtms.entity.DeviceDetails dBlk = getDeviceDetails();
                dBlk.setSerialNumber("200002");
                dBlk.setStatus(com.ina.gtms.enums.StatusType.BLOCK);
                com.ina.gtms.entity.DeviceDetails dEx = getDeviceDetails();
                dEx.setSerialNumber("200003");
                dEx.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);

                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false)))
                        .thenReturn(List.of(dOk, dBlk, dEx));
                ScheduledParameterDetails existRec = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, createScheduledParameterInfo());
                existRec.setSerialNumber("200003");
                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                        any(), any(), anyList())).thenReturn(List.of(existRec));
                when(scheduledParameterDetailsRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

                scheduledParameterMngService.bulkScheduleParameterCreation("job-prm-deep-1", activeCreate);
                verify(bulkJobService).markSuccess("job-prm-deep-1", 1);

                activeCreate.getScheduledParameterInfo().setBulkScheduleParameterInfo(
                        List.of(new BulkScheduleParameterInfo("200003", "{\"k\":1}", null)));
                UUID storeUuid = UUID.fromString(activeCreate.getScheduledParameterInfo().getStoreId());
                ScheduledParameterDetails fbRec = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, createScheduledParameterInfo());
                fbRec.setIsDeleted(false);
                fbRec.setStoreId(storeUuid);
                fbRec.setSerialNumber(null);
                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                        any(), any(), anyList())).thenReturn(java.util.Collections.emptyList());
                when(scheduledParameterDetailsRepository.findAllByMerchantIdAndSerialNumber(any(), eq("200003")))
                        .thenReturn(Optional.of(List.of(fbRec)));
                scheduledParameterMngService.bulkScheduleParameterCreation("job-prm-deep-2", activeCreate);
                verify(bulkJobService).markCompleted(eq("job-prm-deep-2"), any());

                UUID alienPrmId = UUID.randomUUID();
                ScheduledParameterDetails alienPrm = GTMSCommonUtils.copyProperties(ScheduledParameterDetails.class, createScheduledParameterInfo());
                alienPrm.setId(alienPrmId);
                alienPrm.setMerchantId(UUID.randomUUID());
                prepareMockJwtForMerchant(jwtMerch.getId());
                when(scheduledParameterDetailsRepository.findByIdAndIsDeletedFalse(alienPrmId)).thenReturn(Optional.of(alienPrm));
                delReq.setScheduledParameterIds(List.of(new BulkIdsInfo(alienPrmId.toString(), null)));
                scheduledParameterMngService.bulkScheduleParameterDeletion("job-prm-alien", delReq);
                verify(bulkJobService).markFailed("job-prm-alien", 1);

                List<BulkIdsInfo> sOut = new ArrayList<>();
                List<BulkIdsInfo> fOut = new ArrayList<>();
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        scheduledParameterMngService, "processDeleteScheduleParameterBatch",
                        List.of(new BulkIdsInfo(" ", null), new BulkIdsInfo(UUID.randomUUID().toString(), null)),
                        delReq, sOut, fOut);
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        scheduledParameterMngService, "processScheduleParameterBatch",
                        java.util.Collections.emptyList(), activeCreate.getScheduledParameterInfo(),
                        UUID.randomUUID(), UUID.randomUUID(), activeCreate, new ArrayList<>(), new ArrayList<>());
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        scheduledParameterMngService, "processScheduleParameterBatch",
                        List.of(new BulkScheduleParameterInfo("900001", "{\"k\":1}", "pre-fail")),
                        activeCreate.getScheduledParameterInfo(),
                        UUID.randomUUID(), UUID.randomUUID(), activeCreate, new ArrayList<>(), new ArrayList<>());
                org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
}
