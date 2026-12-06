package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedulepackagefiles.*;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.PackageFilesRepository;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import com.ina.gtms.model.common.PaginationRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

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
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import java.util.concurrent.Executor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SchedulePackageFilesServiceTest {

        @Mock
        private SchedulePackageFilesRepository schedulePackageFilesRepository;

        @Mock
        private MerchantDetailsRepository merchantDetailsRepository;

        @Mock
        private StoreDetailsRepository storeDetailsRepository;

        @Mock
        private DeviceDetailsRepository deviceDetailsRepository;

        @Mock
        private AuditDetailsRepository auditDetailsRepository;

        @Mock
        private PackageFilesRepository packageFilesRepository;

        @Mock
        private InaPayMessages messages;

        @Mock
        private BulkJobService bulkJobService;

        @Mock
        private Executor bulkExecutor;

        @Mock
        private AmazonS3Service amazonS3Service;

        @InjectMocks
        private SchedulePackageFilesService schedulePackageFilesService;

        private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

        List<MultipartFile> listOfFiles = getListOfFiles();

        @Test
        void testAddSchedulePackageFilesSuccess() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(schedulePackageFilesRepository.findByMerchantIdAndSerialNumber(any(), any()))
                                .thenReturn(Optional.of(List.of()));
                when(schedulePackageFilesRepository.saveAll(any())).thenReturn(List.of(getSchedulePackageFiles()));
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                schedulePackageFilesService.evaluate(request);
                SchedulePackageFilesResponse response = schedulePackageFilesService.addSchedulePackageFiles(request);
                assertNotNull(response);
                verify(schedulePackageFilesRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
        }

        @Test
        void testAddSchedulePackageFilesWithInvalidMerchantId() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_MERCHANT_ID, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesWithInvalidStoreId() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesWhenStoreIsNotAssociatedWithMerchant() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                StoreDetails storeDetails = getStoreDetails();
                storeDetails.setMerchantId(UUID.randomUUID());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesWithInvalidSerialNumber() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                SchedulePackageFilesResponse response = schedulePackageFilesService.addSchedulePackageFiles(request);
                assertNotNull(response.getOutputData());
        }

        @Test
        void testAddSchedulePackageFilesWithAlreadyExists() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                SchedulePackageFiles schedulePackageFiles = getSchedulePackageFiles();
                schedulePackageFiles.setStoreId(UUID.fromString(request.getSchedulePackageFilesInfo().getStoreId()));
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                SchedulePackageFilesResponse response = schedulePackageFilesService.addSchedulePackageFiles(request);
                assertNotNull(response);
        }

        @Test
        void testAddSchedulePackageFilesThrowsInvalidTimeFormatDueToSameTimes() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                SchedulePackageFilesInfo schedulePackageFilesInfo = request.getSchedulePackageFilesInfo();
                schedulePackageFilesInfo
                                .setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                schedulePackageFilesInfo
                                .setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setSchedulePackageFilesInfo(schedulePackageFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));

                assertEquals(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesThrowsInvalidValidFromDate() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                SchedulePackageFilesInfo schedulePackageFilesInfo = request.getSchedulePackageFilesInfo();
                schedulePackageFilesInfo
                                .setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                schedulePackageFilesInfo
                                .setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setSchedulePackageFilesInfo(schedulePackageFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesThrowsInvalidValidUpToDate() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                SchedulePackageFilesInfo schedulePackageFilesInfo = request.getSchedulePackageFilesInfo();
                schedulePackageFilesInfo
                                .setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                schedulePackageFilesInfo
                                .setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                request.setSchedulePackageFilesInfo(schedulePackageFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_UP_TO_DATE, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesThrowsInvalidInvalidValidFromAndValidUpToDates() {
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                SchedulePackageFilesInfo schedulePackageFilesInfo = request.getSchedulePackageFilesInfo();
                schedulePackageFilesInfo
                                .setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(formatter)));
                schedulePackageFilesInfo
                                .setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setSchedulePackageFilesInfo(schedulePackageFilesInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.addSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testFetchSchedulePackageFilesByIdSuccess() {
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getSchedulePackageFiles()));
                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchSchedulePackageFilesById(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchSchedulePackageFilesByIdWithInvalidId() {
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.fetchSchedulePackageFilesById(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_PACKAGE_FILES_ID, exception.getCode());
        }

        @Test
        void testUpdateSchedulePackageFilesSuccessWhenInstallationTypeChange() {
                SchedulePackageFilesUpdateRequest request = getSchedulePackageFilesUpdateRequest();
                prepareMockJwt();
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getSchedulePackageFiles()));
                when(schedulePackageFilesRepository.save(any())).thenReturn(getSchedulePackageFiles());
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                SchedulePackageFilesResponse response = schedulePackageFilesService.updateSchedulePackageFiles(request);
                assertNotNull(response);
                verify(schedulePackageFilesRepository).save(any(SchedulePackageFiles.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateSchedulePackageFilesSuccessWhenFilesChange() {
                SchedulePackageFilesUpdateRequest request = getSchedulePackageFilesUpdateRequest();
                request.setListOfFilesId(
                                List.of("ac5f2eba-97bf-171a-8197-d4b6f0bb031f",
                                                "ac5f2eba-97bf-171a-8197-d4b6f0bb901f"));
                SchedulePackageFiles schedulePackageFiles = getSchedulePackageFiles();
                schedulePackageFiles.setInstallationType(InstallationType.NONE);
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(schedulePackageFiles));
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                prepareMockJwt();
                when(schedulePackageFilesRepository.save(any())).thenReturn(getSchedulePackageFiles());
                SchedulePackageFilesResponse response = schedulePackageFilesService.updateSchedulePackageFiles(request);
                assertNotNull(response);
                verify(schedulePackageFilesRepository).save(any(SchedulePackageFiles.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateSchedulePackageFilesWithInvalidId() {
                SchedulePackageFilesUpdateRequest request = getSchedulePackageFilesUpdateRequest();
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.updateSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_PACKAGE_FILES_ID, exception.getCode());
        }

        @Test
        void testUpdateSchedulePackageFilesThrowsNoChangeInSchedulePackageInfo() {
                SchedulePackageFilesUpdateRequest request = getSchedulePackageFilesUpdateRequest();
                SchedulePackageFiles schedulePackageFiles = getSchedulePackageFiles();
                schedulePackageFiles.setInstallationType(InstallationType.NONE);
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(schedulePackageFiles));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.updateSchedulePackageFiles(request));
                assertNotNull(exception);
                assertEquals(NO_CHANGE_IN_LIST_OF_FILES, exception.getCode());
        }

        @Test
        void testDeleteSchedulePackageFilesSuccess() {
                SchedulePackageFilesDeleteRequest request = getSchedulePackageFilesDeleteRequest();
                prepareMockJwt();
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getSchedulePackageFiles()));
                SchedulePackageFilesResponse response = schedulePackageFilesService.deleteSchedulePackageFiles(request);
                assertNotNull(response);
                verify(schedulePackageFilesRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
                assertTrue(response.getApiOutContext().getMessage().contains("deleted"));
        }

        @Test
        void testFetchAllSchedulePackageFiles() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                when(schedulePackageFilesRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getSchedulePackageFiles())));
                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchAllSchedulePackageFiles(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchSchedulePackageFilesByStoreIdSuccess() {
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(schedulePackageFilesRepository.findByStoreIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(getSchedulePackageFiles())));
                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchSchedulePackageFilesByStoreId(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchSchedulePackageFilesByStoreIdWithInvalidId() {
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.fetchSchedulePackageFilesByStoreId(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testFetchSchedulePackageFilesByStoreIdThrowsNotFound() {
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(schedulePackageFilesRepository.findByStoreIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of()));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.fetchSchedulePackageFilesByStoreId(request));
                assertNotNull(exception);
                assertEquals(STORE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_FOUND, exception.getCode());
        }

        @Test
        void testFetchSchedulePackageFilesForTerminalSuccess() {
                SchedulePackageFilesForTerminalRequest request = new SchedulePackageFilesForTerminalRequest();
                SchedulePackageFiles schedulePackageFiles = getSchedulePackageFiles();
                schedulePackageFiles.setStatus(SchedulePackageFilesStatus.ACTIVE);
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(schedulePackageFiles)));
                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchSchedulePackageFilesForTerminal(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchSchedulePackageFilesForTerminalWithInvalidSerialNumber() {
                SchedulePackageFilesForTerminalRequest request = new SchedulePackageFilesForTerminalRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.fetchSchedulePackageFilesForTerminal(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testFetchSchedulePackageFilesForTerminalThrowsActiveStatusNotFound() {
                SchedulePackageFilesForTerminalRequest request = new SchedulePackageFilesForTerminalRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.fetchSchedulePackageFilesForTerminal(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testUpdateSchedulePackageFilesAcknowledgementSuccess() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                SchedulePackageFiles schedulePackageFiles = getSchedulePackageFiles();
                schedulePackageFiles.setStatus(SchedulePackageFilesStatus.ACTIVE);
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                prepareMockJwt();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(schedulePackageFiles)));
                when(schedulePackageFilesRepository.save(any())).thenReturn(getSchedulePackageFiles());
                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .updateSchedulePackageFilesAcknowledgement(request);
                assertNotNull(response);
                verify(schedulePackageFilesRepository).save(any(SchedulePackageFiles.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
        }

        @Test
        void testUpdateSchedulePackageFilesAcknowledgementWithInvalidSerialNumber() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.updateSchedulePackageFilesAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testUpdateSchedulePackageFilesAcknowledgementThrowsActiveStatusNotFound() {
                CommonScheduleAckRequest request = new CommonScheduleAckRequest();
                request.setApiInContext(getApiInContext());
                request.setSerialNumber("123456789");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> schedulePackageFilesService.updateSchedulePackageFilesAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testAddSchedulePackageFilesBulkJobTriggered() {
                prepareMockJwt();
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                List<SerialNumbersInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 28; i++) {
                        SerialNumbersInfo info = new SerialNumbersInfo();
                        info.setSerialNumber(String.valueOf(100000 + i));
                        list.add(info);
                }
                request.getSchedulePackageFilesInfo().setSerialNumbersInfo(list);

                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));

                BulkJobStatus mockStatus = BulkJobStatus.builder()
                                .jobId("mock-pkg-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_PACKAGE_FILES)
                                .total(28)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_PACKAGE_FILES), eq(28))).thenReturn(mockStatus);

                SchedulePackageFilesResponse response = schedulePackageFilesService.addSchedulePackageFiles(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals("mock-pkg-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(eq(BulkJobType.SCHEDULE_PACKAGE_FILES), eq(28));
        }

        @Test
        void testBulkSchedulePackageFilesCreationAsyncExecution() {
                prepareMockJwt();
                SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
                List<SerialNumbersInfo> list = new java.util.ArrayList<>();
                for (int i = 0; i < 30; i++) {
                        SerialNumbersInfo info = new SerialNumbersInfo();
                        info.setSerialNumber(String.valueOf(100000 + i));
                        list.add(info);
                }
                request.getSchedulePackageFilesInfo().setSerialNumbersInfo(list);

                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.ofNullable(getPackageFiles()));
                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(java.util.Collections.emptyList());
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(schedulePackageFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                                any(),
                                any(), any()))
                                .thenReturn(java.util.Collections.emptyList());
                when(schedulePackageFilesRepository.saveAll(any())).thenReturn(java.util.Collections.emptyList());

                schedulePackageFilesService.bulkSchedulePackageFilesCreation("job-pkg-123", request);

                verify(bulkJobService).markCompleted(eq("job-pkg-123"), any());
        }

        @Test
        void testFetchAllSchedulePackageFilesWithPagination() {
                prepareMockJwt();
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);

                SchedulePackageFiles packageFiles = getSchedulePackageFiles();
                PageImpl<SchedulePackageFiles> page = new PageImpl<>(List.of(packageFiles), PageRequest.of(0, 10), 1);

                when(schedulePackageFilesRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(page);

                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchAllSchedulePackageFiles(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(0, response.getPageDetails().getPageNumber());
                assertEquals(10, response.getPageDetails().getPageSize());
                assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testFetchSchedulePackageFilesByStoreIdWithPagination() {
                prepareMockJwt();
                SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
                request.setApiInContext(getApiInContext());
                request.setGtmsCommonRequest(getGtmsCommonRequest());
                request.setPageNumber(0);
                request.setPageSize(5);

                UUID storeId = request.getGtmsCommonRequest().getId();
                StoreDetails store = getStoreDetails();
                when(storeDetailsRepository.findByIdAndIsDeleted(eq(storeId), eq(Boolean.FALSE)))
                                .thenReturn(Optional.of(store));

                SchedulePackageFiles packageFiles = getSchedulePackageFiles();
                PageImpl<SchedulePackageFiles> page = new PageImpl<>(List.of(packageFiles), PageRequest.of(0, 5), 1);

                when(schedulePackageFilesRepository.findAllByStoreIdAndIsDeletedFalse(eq(storeId), any(Pageable.class)))
                                .thenReturn(page);

                SchedulePackageFilesResponse response = schedulePackageFilesService
                                .fetchSchedulePackageFilesByStoreId(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(0, response.getPageDetails().getPageNumber());
                assertEquals(5, response.getPageDetails().getPageSize());
                assertEquals(1L, response.getPageDetails().getTotalElements());
        }

        @Test
        void testDeleteSchedulePackageFilesBulkJobAsync() {
                prepareMockJwt();
                SchedulePackageFilesDeleteRequest request = new SchedulePackageFilesDeleteRequest();
                request.setApiInContext(getApiInContext());
                List<BulkIdsInfo> ids = new ArrayList<>();
                for (int i = 0; i < 26; i++) {
                        ids.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
                }
                request.setSchedulePackageFilesIds(ids);

                BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                                .jobId("test-delete-package-job-id")
                                .bulkJobType(BulkJobType.SCHEDULE_PACKAGE_FILES)
                                .total(26)
                                .status("IN_PROGRESS")
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_PACKAGE_FILES), eq(26)))
                                .thenReturn(mockJobStatus);

                SchedulePackageFilesResponse response = schedulePackageFilesService.deleteSchedulePackageFiles(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals("test-delete-package-job-id", response.getBulkJobStatus().getJobId());
                verify(bulkJobService).createJob(BulkJobType.SCHEDULE_PACKAGE_FILES, 26);
        }

        @Test
        void testBulkSchedulePackageFilesDeletion() {
                prepareMockJwt();
                SchedulePackageFilesDeleteRequest request = new SchedulePackageFilesDeleteRequest();
                request.setApiInContext(getApiInContext());
                request.setEventType(EventType.SCHEDULEPACKAGEFILES);
                request.setEventSubType(EventSubType.DELETE);
                List<BulkIdsInfo> ids = new ArrayList<>();
                UUID id1 = UUID.randomUUID();
                UUID id2 = UUID.randomUUID();
                ids.add(new BulkIdsInfo(id1.toString(), null));
                ids.add(new BulkIdsInfo(id2.toString(), null));
                request.setSchedulePackageFilesIds(ids);

                SchedulePackageFiles packageFiles = new SchedulePackageFiles();
                packageFiles.setId(id1);
                packageFiles.setMerchantId(UUID.randomUUID());
                packageFiles.setIsDeleted(false);

                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(id1))
                                .thenReturn(Optional.of(packageFiles));
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(id2))
                                .thenReturn(Optional.empty());
                when(messages.get(anyString())).thenReturn("Invalid id");

                schedulePackageFilesService.bulkSchedulePackageFilesDeletion("test-package-job-id", request);

                verify(bulkJobService).markSuccess(eq("test-package-job-id"), eq(1));
                verify(bulkJobService).markFailed(eq("test-package-job-id"), eq(1));
                verify(bulkJobService).markCompleted(eq("test-package-job-id"), any());
        }

        @Test
        void testBulkCreationDeletionEdgesAndPaginationBranches() {
                prepareMockJwt();
                when(messages.get(anyString())).thenReturn("msg");

                // 1. bulkSchedulePackageFilesCreation mixed batch + outer catch
                SchedulePackageFilesCreateRequest createReq = getSchedulePackageFilesCreateRequest();
                SerialNumbersInfo preFailed = new SerialNumbersInfo();
                preFailed.setSerialNumber("100001");
                preFailed.setFailedReason("dup");
                SerialNumbersInfo batchHit = new SerialNumbersInfo();
                batchHit.setSerialNumber("100002");
                SerialNumbersInfo singleFallback = new SerialNumbersInfo();
                singleFallback.setSerialNumber("100003");
                SerialNumbersInfo missing = new SerialNumbersInfo();
                missing.setSerialNumber("100004");
                createReq.getSchedulePackageFilesInfo().setSerialNumbersInfo(List.of(preFailed, batchHit, singleFallback, missing));

                PackageFiles pf = getPackageFiles();
                when(packageFilesRepository.findByMerchantIdAndFileTypeAndIsDeleted(any(), any(), anyBoolean()))
                                .thenReturn(Optional.of(pf));
                DeviceDetails dBatch = getDeviceDetails();
                dBatch.setSerialNumber("100002");
                DeviceDetails dSingle = getDeviceDetails();
                dSingle.setSerialNumber("100003");
                when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false))).thenReturn(List.of(dBatch));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                                .thenAnswer(inv -> "100003".equals(inv.getArgument(0)) ? dSingle : null);
                when(schedulePackageFilesRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

                schedulePackageFilesService.bulkSchedulePackageFilesCreation("job-pkg-1", createReq);
                verify(bulkJobService).markSuccess("job-pkg-1", 2);
                verify(bulkJobService).markFailed("job-pkg-1", 2);
                verify(bulkJobService).markCompleted(eq("job-pkg-1"), any());

                createReq.getSchedulePackageFilesInfo().setMerchantId("bad-uuid");
                schedulePackageFilesService.bulkSchedulePackageFilesCreation("job-pkg-err", createReq);
                verify(bulkJobService).markCompleted(eq("job-pkg-err"), any());

                // 2. bulkSchedulePackageFilesDeletion edge cases (null, preFailed, blank, bad uuid, outer catch)
                SchedulePackageFilesDeleteRequest delReq = new SchedulePackageFilesDeleteRequest();
                delReq.setApiInContext(getApiInContext());
                delReq.setEventType(EventType.SCHEDULEPACKAGEFILES);
                delReq.setEventSubType(EventSubType.DELETE);
                List<BulkIdsInfo> mixed = new ArrayList<>();
                mixed.add(new BulkIdsInfo("x", "pre-fail"));
                mixed.add(new BulkIdsInfo(" ", null));
                mixed.add(new BulkIdsInfo("not-uuid", null));
                delReq.setSchedulePackageFilesIds(mixed);
                schedulePackageFilesService.bulkSchedulePackageFilesDeletion("job-pkg-del-mix", delReq);
                verify(bulkJobService).markFailed("job-pkg-del-mix", 3);

                delReq.setSchedulePackageFilesIds(null);
                schedulePackageFilesService.bulkSchedulePackageFilesDeletion("job-pkg-del-null", delReq);
                verify(bulkJobService).markCompleted(eq("job-pkg-del-null"), any());

                // 3. fetchAllSchedulePackageFiles with empty-page total>0 + merchant role fallback
                PaginationRequest pReq = new PaginationRequest();
                pReq.setApiInContext(getApiInContext());
                Pageable pg = PageRequest.of(1, 10);
                var emptyPage = new PageImpl<SchedulePackageFiles>(java.util.Collections.emptyList(), pg, 3);
                when(schedulePackageFilesRepository.findAllByIsDeletedFalse(any())).thenReturn(emptyPage);
                assertTrue(((List<?>) schedulePackageFilesService.fetchAllSchedulePackageFiles(pReq).getOutputData()).isEmpty());

                MerchantDetails jwtMerch = getMerchantDetails();
                jwtMerch.setName("test-merchant-name");
                prepareMockJwtForMerchant(jwtMerch.getId());
                when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
                when(schedulePackageFilesRepository.findAllByMerchantIdAndIsDeletedFalse(eq(jwtMerch.getId()), any())).thenReturn(null);
                SchedulePackageFiles spf = getSchedulePackageFiles();
                spf.setMerchantId(jwtMerch.getId());
                when(schedulePackageFilesRepository.findAllByIsDeletedFalse()).thenReturn(List.of(spf));
                assertEquals(1, ((List<?>) schedulePackageFilesService.fetchAllSchedulePackageFiles(pReq).getOutputData()).size());

                // 4. updateSchedulePackageFiles with different fileType + ACTIVE + FCM
                prepareMockJwtForRoleBasedAccess();
                SchedulePackageFiles existing = getSchedulePackageFiles();
                SchedulePackageFilesUpdateRequest updReq = getSchedulePackageFilesUpdateRequest();
                updReq.setFileType(FileType.FIRMWARE);
                updReq.setStatus(SchedulePackageFilesStatus.ACTIVE);
                existing.setFileType(FileType.PACKAGE);
                updReq.setListOfFilesId(List.of("ac5f2eba-97bf-171a-8197-d4b6f0bb031f"));
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existing));
                DeviceDetails fcmDev = getDeviceDetails();
                fcmDev.setFcmAccessToken("fcm-tok");
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), eq(false))).thenReturn(fcmDev);
                when(schedulePackageFilesRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
                assertNotNull(schedulePackageFilesService.updateSchedulePackageFiles(updReq));

                // 5. processSerialNumberBatch deep branches: ACTIVE+FCM, BLOCK device, batch existing hit, single fallback hit, all-failed early return
                SchedulePackageFilesCreateRequest activeCreate = getSchedulePackageFilesCreateRequest();
                activeCreate.getSchedulePackageFilesInfo().setStatus(SchedulePackageFilesStatus.ACTIVE);
                SerialNumbersInfo sOk = new SerialNumbersInfo("200001", null);
                SerialNumbersInfo sBlk = new SerialNumbersInfo("200002", null);
                SerialNumbersInfo sExist = new SerialNumbersInfo("200003", null);
                activeCreate.getSchedulePackageFilesInfo().setSerialNumbersInfo(List.of(sOk, sBlk, sExist));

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
                SchedulePackageFiles existRec = getSchedulePackageFiles();
                existRec.setSerialNumber("200003");
                when(schedulePackageFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                        any(), any(), anyList())).thenReturn(List.of(existRec));
                when(schedulePackageFilesRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

                schedulePackageFilesService.bulkSchedulePackageFilesCreation("job-pkg-deep-1", activeCreate);
                verify(bulkJobService).markSuccess("job-pkg-deep-1", 1);

                // Fallback single lookup + all-failed early return
                activeCreate.getSchedulePackageFilesInfo().setSerialNumbersInfo(List.of(new SerialNumbersInfo("200003", null)));
                UUID storeUuid = UUID.fromString(activeCreate.getSchedulePackageFilesInfo().getStoreId());
                SchedulePackageFiles fbRec = getSchedulePackageFiles();
                fbRec.setIsDeleted(false);
                fbRec.setStoreId(storeUuid);
                fbRec.setSerialNumber(null);
                when(schedulePackageFilesRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                        any(), any(), anyList())).thenReturn(java.util.Collections.emptyList());
                when(schedulePackageFilesRepository.findByMerchantIdAndSerialNumber(any(), eq("200003")))
                        .thenReturn(Optional.of(List.of(fbRec)));
                schedulePackageFilesService.bulkSchedulePackageFilesCreation("job-pkg-deep-2", activeCreate);
                verify(bulkJobService).markCompleted(eq("job-pkg-deep-2"), any());

                UUID alienPkgId = UUID.randomUUID();
                SchedulePackageFiles alienPkg = getSchedulePackageFiles();
                alienPkg.setId(alienPkgId);
                alienPkg.setMerchantId(UUID.randomUUID());
                prepareMockJwtForMerchant(jwtMerch.getId());
                when(schedulePackageFilesRepository.findByIdAndIsDeletedFalse(alienPkgId)).thenReturn(Optional.of(alienPkg));
                delReq.setSchedulePackageFilesIds(List.of(new BulkIdsInfo(alienPkgId.toString(), null)));
                schedulePackageFilesService.bulkSchedulePackageFilesDeletion("job-pkg-alien", delReq);
                verify(bulkJobService).markFailed("job-pkg-alien", 1);

                List<BulkIdsInfo> sOut = new ArrayList<>();
                List<BulkIdsInfo> fOut = new ArrayList<>();
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        schedulePackageFilesService, "processDeleteSchedulePackageFilesBatch",
                        java.util.Collections.emptyList(), delReq, sOut, fOut);
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        schedulePackageFilesService, "processDeleteSchedulePackageFilesBatch",
                        java.util.Arrays.asList(null, new BulkIdsInfo(" ", null)), delReq, sOut, fOut);
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        schedulePackageFilesService, "processSchedulePackageFilesBatch",
                        java.util.Collections.emptyList(), activeCreate.getSchedulePackageFilesInfo(),
                        UUID.randomUUID(), UUID.randomUUID(), new ArrayList<>(), activeCreate, new ArrayList<>(), new ArrayList<>());
                org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                        schedulePackageFilesService, "processSchedulePackageFilesBatch",
                        List.of(new SerialNumbersInfo("900001", "pre-fail")), activeCreate.getSchedulePackageFilesInfo(),
                        UUID.randomUUID(), UUID.randomUUID(), new ArrayList<>(), activeCreate, new ArrayList<>(), new ArrayList<>());
                org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
}
