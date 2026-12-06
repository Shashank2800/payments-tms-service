package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduleconfigfiles.*;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.ina.gtms.model.common.PaginationRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getStoreDetails;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import java.util.concurrent.Executor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduleConfigFilesServiceTest {

        @Mock
        private ScheduleConfigFilesRepository scheduleConfigFilesRepository;

        @Mock
        private MerchantDetailsRepository merchantDetailsRepository;

        @Mock
        private StoreDetailsRepository storeDetailsRepository;

        @Mock
        private DeviceDetailsRepository deviceDetailsRepository;

        @Mock
        private AuditDetailsRepository auditDetailsRepository;

        @Mock
        private InaPayMessages messages;

        @Mock
        private BulkJobService bulkJobService;

        @Mock
        private Executor bulkExecutor;

        @InjectMocks
        private ScheduleConfigFilesService scheduleConfigFilesService;

        private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

        @Test
        void testAddScheduleConfigFilesSuccess() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(scheduleConfigFilesRepository.findByMerchantIdAndSerialNumber(any(), any()))
                                .thenReturn(Optional.of(List.of()));
                when(scheduleConfigFilesRepository.saveAll(any())).thenReturn(List.of(getScheduleConfigFiles()));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                scheduleConfigFilesService.evaluate(request);
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.addScheduleConfigFiles(request);
                assertNotNull(response);
                verify(scheduleConfigFilesRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
        }

        @Test
        void testAddScheduleConfigFilesWithInvalidMerchantId() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                prepareMockJwtForRoleBasedAccess();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_MERCHANT_ID, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesWithInvalidStoreId() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                prepareMockJwtForRoleBasedAccess();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesWhenStoreIsNotAssociatedWithMerchant() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                StoreDetails storeDetails = getStoreDetails();
                storeDetails.setMerchantId(UUID.randomUUID());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesWithInvalidSerialNumber() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                prepareMockJwtForRoleBasedAccess();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.addScheduleConfigFiles(request);
                assertNotNull(response.getOutputData());
        }

        @Test
        void testAddScheduleConfigFilesWithAlreadyExists() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
                scheduleConfigFiles.setStoreId(UUID.fromString(request.getScheduleConfigFilesInfo().getStoreId()));
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.addScheduleConfigFiles(request);
                assertNotNull(response);
        }

        @Test
        void testAddScheduleConfigFilesThrowsInvalidTimeFormatDueToSameTimes() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                ScheduleConfigFilesInfo scheduleConfigFilesInfo = request.getScheduleConfigFilesInfo();
                scheduleConfigFilesInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduleConfigFilesInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setScheduleConfigFilesInfo(scheduleConfigFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesThrowsInvalidValidFromDate() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                ScheduleConfigFilesInfo scheduleConfigFilesInfo = request.getScheduleConfigFilesInfo();
                scheduleConfigFilesInfo
                                .setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                scheduleConfigFilesInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setScheduleConfigFilesInfo(scheduleConfigFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesThrowsInvalidValidUpToDate() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                ScheduleConfigFilesInfo scheduleConfigFilesInfo = request.getScheduleConfigFilesInfo();
                scheduleConfigFilesInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduleConfigFilesInfo
                                .setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                request.setScheduleConfigFilesInfo(scheduleConfigFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_UP_TO_DATE, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesThrowsInvalidInvalidValidFromAndValidUpToDates() {
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                ScheduleConfigFilesInfo scheduleConfigFilesInfo = request.getScheduleConfigFilesInfo();
                scheduleConfigFilesInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(formatter)));
                scheduleConfigFilesInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setScheduleConfigFilesInfo(scheduleConfigFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.addScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testFetchScheduleConfigFilesByIdSuccess() {
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                prepareMockJwtForRoleBasedAccess();
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getScheduleConfigFiles()));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.fetchScheduleConfigFilesById(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleConfigFilesByIdWithInvalidId() {
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.fetchScheduleConfigFilesById(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_CONFIG_FILES_ID, exception.getCode());
        }

        @Test
        void testUpdateScheduleConfigFilesSuccess() {
                ScheduleConfigFilesUpdateRequest request = getScheduleConfigFilesUpdateRequest();
                prepareMockJwt();
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getScheduleConfigFiles()));
                when(scheduleConfigFilesRepository.save(any())).thenReturn(getScheduleConfigFiles());
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.updateScheduleConfigFiles(request);
                assertNotNull(response);
                verify(scheduleConfigFilesRepository).save(any(ScheduleConfigFiles.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateScheduleConfigFilesWithInvalidId() {
                ScheduleConfigFilesUpdateRequest request = getScheduleConfigFilesUpdateRequest();
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.updateScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_CONFIG_FILES_ID, exception.getCode());
        }

        @Test
        void testUpdateScheduleConfigFilesThrowsNoChangeInScheduleConfigInfo() {
                ScheduleConfigFilesUpdateRequest request = getScheduleConfigFilesUpdateRequest();
                ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
                scheduleConfigFiles.setScheduleConfigInfo("information");
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(scheduleConfigFiles));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.updateScheduleConfigFiles(request));
                assertNotNull(exception);
                assertEquals(NO_CHANGE_IN_SCHEDULE_CONFIG_INFO, exception.getCode());
        }

        @Test
        void testDeleteScheduleConfigFilesSuccess() {
                ScheduleConfigFilesDeleteRequest request = getScheduleConfigFilesDeleteRequest();
                prepareMockJwt();
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getScheduleConfigFiles()));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.deleteScheduleConfigFiles(request);
                assertNotNull(response);
                verify(scheduleConfigFilesRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
                assertTrue(response.getApiOutContext().getMessage().contains("deleted"));
        }

        @Test
        void testFetchAllScheduleConfigFiles() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                when(scheduleConfigFilesRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getScheduleConfigFiles())));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService.fetchAllScheduleConfigFiles(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleConfigFilesByStoreIdSuccess() {
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                prepareMockJwtForRoleBasedAccess();
                when(scheduleConfigFilesRepository.findByStoreIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(getScheduleConfigFiles())));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService
                                .fetchScheduleConfigFilesByStoreId(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleConfigFilesByStoreIdWithInvalidId() {
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.fetchScheduleConfigFilesByStoreId(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testFetchScheduleConfigFilesByStoreIdThrowsNotFound() {
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduleConfigFilesRepository.findByStoreIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of()));
                prepareMockJwtForRoleBasedAccess();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.fetchScheduleConfigFilesByStoreId(request));
                assertNotNull(exception);
                assertEquals(STORE_ASSOCIATED_SCHEDULE_CONFIG_FILES_NOT_FOUND, exception.getCode());
        }

        @Test
        void testFetchScheduleConfigFilesForTerminalSuccess() {
                ScheduleConfigFilesForTerminalRequest request = new ScheduleConfigFilesForTerminalRequest();
                ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
                scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.ACTIVE);
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(scheduleConfigFiles)));
                ScheduleConfigFilesResponse response = scheduleConfigFilesService
                                .fetchScheduleConfigFilesForTerminal(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleConfigFilesForTerminalWithInvalidSerialNumber() {
                ScheduleConfigFilesForTerminalRequest request = new ScheduleConfigFilesForTerminalRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.fetchScheduleConfigFilesForTerminal(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testFetchScheduleConfigFilesForTerminalThrowsActiveStatusNotFound() {
                ScheduleConfigFilesForTerminalRequest request = new ScheduleConfigFilesForTerminalRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.fetchScheduleConfigFilesForTerminal(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testUpdateScheduleConfigFilesAcknowledgementSuccess() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                ScheduleConfigFiles scheduleConfigFiles = getScheduleConfigFiles();
                scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.ACTIVE);
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                prepareMockJwt();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(scheduleConfigFiles)));
                when(scheduleConfigFilesRepository.save(any())).thenReturn(getScheduleConfigFiles());
                ScheduleConfigFilesResponse response = scheduleConfigFilesService
                                .updateScheduleConfigFilesAcknowledgement(request);
                assertNotNull(response);
                verify(scheduleConfigFilesRepository).save(any(ScheduleConfigFiles.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateScheduleConfigFilesAcknowledgementWithInvalidSerialNumber() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.updateScheduleConfigFilesAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testUpdateScheduleConfigFilesAcknowledgementThrowsActiveStatusNotFound() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                prepareMockJwtForRoleBasedAccess();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleConfigFilesService.updateScheduleConfigFilesAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testAddScheduleConfigFilesBulkJobTriggered() {
                prepareMockJwt();
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                List<SerialNumbersInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 28; i++) {
                        SerialNumbersInfo info = new SerialNumbersInfo();
                        info.setSerialNumber(String.valueOf(100000 + i));
                        list.add(info);
                }
                request.getScheduleConfigFilesInfo().setSerialNumbersInfo(list);

                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));

                BulkJobStatus mockStatus = BulkJobStatus.builder()
                                .jobId("mock-config-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_CONFIG_FILES)
                                .total(28)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_CONFIG_FILES), eq(28))).thenReturn(mockStatus);

                ScheduleConfigFilesResponse response = scheduleConfigFilesService.addScheduleConfigFiles(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals("mock-config-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(eq(BulkJobType.SCHEDULE_CONFIG_FILES), eq(28));
        }

        @Test
        void testBulkScheduleConfigFilesCreationAsyncExecution() {
                prepareMockJwt();
                ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
                List<SerialNumbersInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 30; i++) {
                        SerialNumbersInfo info = new SerialNumbersInfo();
                        info.setSerialNumber(String.valueOf(100000 + i));
                        list.add(info);
                }
                request.getScheduleConfigFilesInfo().setSerialNumbersInfo(list);

                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(java.util.Collections.emptyList());
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduleConfigFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                                any(), any(),
                                any()))
                                .thenReturn(java.util.Collections.emptyList());
                when(scheduleConfigFilesRepository.saveAll(any())).thenReturn(java.util.Collections.emptyList());

                scheduleConfigFilesService.bulkScheduleConfigFilesCreation("job-config-123", request);

                verify(bulkJobService).markCompleted(eq("job-config-123"), any());
        }

        @Test
        void testFetchAllScheduleConfigFilesWithPagination() {
                prepareMockJwt();
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);

                ScheduleConfigFiles configFiles = getScheduleConfigFiles();
                PageImpl<ScheduleConfigFiles> page = new PageImpl<>(List.of(configFiles), PageRequest.of(0, 10), 1);

                when(scheduleConfigFilesRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(page);

                ScheduleConfigFilesResponse response = scheduleConfigFilesService.fetchAllScheduleConfigFiles(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(0, response.getPageDetails().getPageNumber());
                assertEquals(10, response.getPageDetails().getPageSize());
                assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testFetchScheduleConfigFilesByStoreIdWithPagination() {
                prepareMockJwt();
                ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                request.setPageNumber(0);
                request.setPageSize(5);

                UUID storeId = request.getGtmsCommonRequest().getId();
                StoreDetails store = getStoreDetails();
                when(storeDetailsRepository.findByIdAndIsDeleted(eq(storeId), eq(Boolean.FALSE)))
                                .thenReturn(Optional.of(store));

                ScheduleConfigFiles configFiles = getScheduleConfigFiles();
                PageImpl<ScheduleConfigFiles> page = new PageImpl<>(List.of(configFiles), PageRequest.of(0, 5), 1);

                when(scheduleConfigFilesRepository.findAllByStoreIdAndIsDeletedFalse(eq(storeId), any(Pageable.class)))
                                .thenReturn(page);

                ScheduleConfigFilesResponse response = scheduleConfigFilesService
                                .fetchScheduleConfigFilesByStoreId(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(0, response.getPageDetails().getPageNumber());
                assertEquals(5, response.getPageDetails().getPageSize());
                assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testDeleteScheduleConfigFilesBulkJobAsync() {
                prepareMockJwt();
                ScheduleConfigFilesDeleteRequest request = new ScheduleConfigFilesDeleteRequest();
                request.setApiInContext(getApiInContext());
                List<BulkIdsInfo> ids = new ArrayList<>();
                for (int i = 0; i < 26; i++) {
                        ids.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
                }
                request.setScheduleConfigFilesIds(ids);

                BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                                .jobId("test-delete-config-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_CONFIG_FILES)
                                .total(26)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_CONFIG_FILES), eq(26)))
                                .thenReturn(mockJobStatus);

                ScheduleConfigFilesResponse response = scheduleConfigFilesService.deleteScheduleConfigFiles(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals("test-delete-config-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(BulkJobType.SCHEDULE_CONFIG_FILES, 26);
        }

        @Test
        void testBulkScheduleConfigFilesDeletion() {
                prepareMockJwt();
                ScheduleConfigFilesDeleteRequest request = new ScheduleConfigFilesDeleteRequest();
                request.setApiInContext(getApiInContext());
                request.setEventType(EventType.SCHEDULECONFIGFILES);
                request.setEventSubType(EventSubType.DELETE);
                List<BulkIdsInfo> ids = new ArrayList<>();
                UUID id1 = UUID.randomUUID();
                UUID id2 = UUID.randomUUID();
                ids.add(new BulkIdsInfo(id1.toString(), null));
                ids.add(new BulkIdsInfo(id2.toString(), null));
                request.setScheduleConfigFilesIds(ids);

                ScheduleConfigFiles configFiles = new ScheduleConfigFiles();
                configFiles.setId(id1);
                configFiles.setMerchantId(UUID.randomUUID());
                configFiles.setIsDeleted(false);

                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(id1))
                                .thenReturn(Optional.of(configFiles));
                when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(id2))
                                .thenReturn(Optional.empty());
                when(messages.get(anyString())).thenReturn("Invalid id");

                scheduleConfigFilesService.bulkScheduleConfigFilesDeletion("test-config-job-id", request);

                verify(bulkJobService).markSuccess(eq("test-config-job-id"), eq(1));
                verify(bulkJobService).markFailed(eq("test-config-job-id"), eq(1));
                verify(bulkJobService).markCompleted(eq("test-config-job-id"), any());
        }

    @Test
    void testBulkCreationDeletionAndPaginationEdgeBranches() {
        prepareMockJwt();
        when(messages.get(anyString())).thenReturn("msg");

        ScheduleConfigFilesCreateRequest createReq = getScheduleConfigFilesCreateRequest();
        SerialNumbersInfo preFailed = new SerialNumbersInfo();
        preFailed.setSerialNumber("100001");
        preFailed.setFailedReason("dup");
        SerialNumbersInfo batchHit = new SerialNumbersInfo();
        batchHit.setSerialNumber("100002");
        SerialNumbersInfo singleFallback = new SerialNumbersInfo();
        singleFallback.setSerialNumber("100003");
        SerialNumbersInfo missing = new SerialNumbersInfo();
        missing.setSerialNumber("100004");
        createReq.getScheduleConfigFilesInfo().setSerialNumbersInfo(List.of(preFailed, batchHit, singleFallback, missing));

        DeviceDetails dBatch = getDeviceDetails();
        dBatch.setSerialNumber("100002");
        DeviceDetails dSingle = getDeviceDetails();
        dSingle.setSerialNumber("100003");
        when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false))).thenReturn(List.of(dBatch));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenAnswer(inv -> "100003".equals(inv.getArgument(0)) ? dSingle : null);
        when(scheduleConfigFilesRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        scheduleConfigFilesService.bulkScheduleConfigFilesCreation("job-cfg-1", createReq);
        verify(bulkJobService).markSuccess("job-cfg-1", 2);
        verify(bulkJobService).markFailed("job-cfg-1", 2);
        verify(bulkJobService).markCompleted(eq("job-cfg-1"), any());

        createReq.getScheduleConfigFilesInfo().setMerchantId("bad-uuid");
        scheduleConfigFilesService.bulkScheduleConfigFilesCreation("job-cfg-err", createReq);
        verify(bulkJobService).markCompleted(eq("job-cfg-err"), any());

        // Deletion edge branches
        ScheduleConfigFilesDeleteRequest delReq = new ScheduleConfigFilesDeleteRequest();
        delReq.setApiInContext(getApiInContext());
        delReq.setEventType(EventType.SCHEDULECONFIGFILES);
        delReq.setEventSubType(EventSubType.DELETE);
        List<BulkIdsInfo> mixed = new ArrayList<>();
        mixed.add(new BulkIdsInfo("x", "pre-fail"));
        mixed.add(new BulkIdsInfo(" ", null));
        mixed.add(new BulkIdsInfo("not-uuid", null));
        delReq.setScheduleConfigFilesIds(mixed);
        scheduleConfigFilesService.bulkScheduleConfigFilesDeletion("job-cfg-del-mix", delReq);
        verify(bulkJobService).markFailed("job-cfg-del-mix", 3);

        delReq.setScheduleConfigFilesIds(null);
        scheduleConfigFilesService.bulkScheduleConfigFilesDeletion("job-cfg-del-null", delReq);
        verify(bulkJobService).markCompleted(eq("job-cfg-del-null"), any());

        // Pagination empty total>0 + merchant filter + store empty total>0
        PaginationRequest pReq = new PaginationRequest();
        pReq.setApiInContext(getApiInContext());
        Pageable pg = PageRequest.of(1, 10);
        var emptyPage = new PageImpl<ScheduleConfigFiles>(java.util.Collections.emptyList(), pg, 4);
        when(scheduleConfigFilesRepository.findAllByIsDeletedFalse(any())).thenReturn(emptyPage);
        assertTrue(((List<?>) scheduleConfigFilesService.fetchAllScheduleConfigFiles(pReq).getOutputData()).isEmpty());

        MerchantDetails jwtMerch = getMerchantDetails();
        jwtMerch.setName("test-merchant-name");
        prepareMockJwtForMerchant(jwtMerch.getId());
        when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
        when(scheduleConfigFilesRepository.findAllByMerchantIdAndIsDeletedFalse(eq(jwtMerch.getId()), any())).thenReturn(null);
        ScheduleConfigFiles scf = getScheduleConfigFiles();
        scf.setMerchantId(jwtMerch.getId());
        when(scheduleConfigFilesRepository.findAllByIsDeletedFalse()).thenReturn(List.of(scf));
        assertEquals(1, ((List<?>) scheduleConfigFilesService.fetchAllScheduleConfigFiles(pReq).getOutputData()).size());

        prepareMockJwtForRoleBasedAccess();
        ScheduleConfigFilesGetRequest storeReq = new ScheduleConfigFilesGetRequest();
        storeReq.setApiInContext(getApiInContext());
        storeReq.setGtmsCommonRequest(getGtmsCommonRequest());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(getStoreDetails()));
        when(scheduleConfigFilesRepository.findAllByStoreIdAndIsDeletedFalse(any(), any())).thenReturn(emptyPage);
        assertTrue(((List<?>) scheduleConfigFilesService.fetchScheduleConfigFilesByStoreId(storeReq).getOutputData()).isEmpty());

        // processSerialNumberBatch deep branches: ACTIVE+FCM, BLOCK, existing batch hit & fallback single hit
        ScheduleConfigFilesCreateRequest activeCreate = getScheduleConfigFilesCreateRequest();
        activeCreate.getScheduleConfigFilesInfo().setStatus(ScheduleConfigFilesStatus.ACTIVE);
        SerialNumbersInfo sOk = new SerialNumbersInfo("200001", null);
        SerialNumbersInfo sBlk = new SerialNumbersInfo("200002", null);
        SerialNumbersInfo sExist = new SerialNumbersInfo("200003", null);
        activeCreate.getScheduleConfigFilesInfo().setSerialNumbersInfo(List.of(sOk, sBlk, sExist));

        DeviceDetails dOk = getDeviceDetails();
        dOk.setSerialNumber("200001");
        dOk.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);
        dOk.setFcmAccessToken("tok-200001");
        DeviceDetails dBlk = getDeviceDetails();
        dBlk.setSerialNumber("200002");
        dBlk.setStatus(com.ina.gtms.enums.StatusType.BLOCK);
        DeviceDetails dEx = getDeviceDetails();
        dEx.setSerialNumber("200003");
        dEx.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);

        when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false)))
                .thenReturn(List.of(dOk, dBlk, dEx));
        ScheduleConfigFiles existRec = getScheduleConfigFiles();
        existRec.setSerialNumber("200003");
        when(scheduleConfigFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                any(), any(), anyList())).thenReturn(List.of(existRec));
        when(scheduleConfigFilesRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        scheduleConfigFilesService.bulkScheduleConfigFilesCreation("job-cfg-deep-1", activeCreate);
        verify(bulkJobService).markSuccess("job-cfg-deep-1", 1);

        activeCreate.getScheduleConfigFilesInfo().setSerialNumbersInfo(List.of(new SerialNumbersInfo("200003", null)));
        UUID storeUuid = UUID.fromString(activeCreate.getScheduleConfigFilesInfo().getStoreId());
        ScheduleConfigFiles fbRec = getScheduleConfigFiles();
        fbRec.setIsDeleted(false);
        fbRec.setStoreId(storeUuid);
        fbRec.setSerialNumber(null);
        when(scheduleConfigFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                any(), any(), anyList())).thenReturn(java.util.Collections.emptyList());
        when(scheduleConfigFilesRepository.findByMerchantIdAndSerialNumber(any(), eq("200003")))
                .thenReturn(Optional.of(List.of(fbRec)));
        scheduleConfigFilesService.bulkScheduleConfigFilesCreation("job-cfg-deep-2", activeCreate);
        verify(bulkJobService).markCompleted(eq("job-cfg-deep-2"), any());

        UUID alienCfgId = UUID.randomUUID();
        ScheduleConfigFiles alienCfg = getScheduleConfigFiles();
        alienCfg.setId(alienCfgId);
        alienCfg.setMerchantId(UUID.randomUUID());
        prepareMockJwtForMerchant(jwtMerch.getId());
        when(scheduleConfigFilesRepository.findByIdAndIsDeletedFalse(alienCfgId)).thenReturn(Optional.of(alienCfg));
        delReq.setScheduleConfigFilesIds(List.of(new BulkIdsInfo(alienCfgId.toString(), null)));
        scheduleConfigFilesService.bulkScheduleConfigFilesDeletion("job-cfg-alien", delReq);
        verify(bulkJobService).markFailed("job-cfg-alien", 1);

        List<BulkIdsInfo> sOut = new ArrayList<>();
        List<BulkIdsInfo> fOut = new ArrayList<>();
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleConfigFilesService, "processDeleteScheduleConfigFilesBatch",
                java.util.Collections.emptyList(), delReq, sOut, fOut);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleConfigFilesService, "processDeleteScheduleConfigFilesBatch",
                java.util.Arrays.asList(null, new BulkIdsInfo(" ", null)), delReq, sOut, fOut);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleConfigFilesService, "processScheduleConfigFilesBatch",
                java.util.Collections.emptyList(), activeCreate.getScheduleConfigFilesInfo(),
                UUID.randomUUID(), UUID.randomUUID(), activeCreate, new ArrayList<>(), new ArrayList<>());
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleConfigFilesService, "processScheduleConfigFilesBatch",
                List.of(new SerialNumbersInfo("900001", "pre-fail")), activeCreate.getScheduleConfigFilesInfo(),
                UUID.randomUUID(), UUID.randomUUID(), activeCreate, new ArrayList<>(), new ArrayList<>());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
