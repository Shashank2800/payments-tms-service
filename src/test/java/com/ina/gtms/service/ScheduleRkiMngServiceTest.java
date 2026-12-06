package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.schedule.GetBySerialNumberRequest;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.schedulerki.*;
import com.ina.gtms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executor;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getRkiScheduleAckRequest;
import static com.ina.gtms.enums.RKIActionType.INJECT;
import static com.ina.gtms.enums.RKIActionType.ROTATE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduleRkiMngServiceTest {

        @Mock
        private ScheduledRkiKeysRepository scheduledRkiKeysRepository;

        @Mock
        private MerchantDetailsRepository merchantDetailsRepository;

        @Mock
        private StoreDetailsRepository storeDetailsRepository;

        @Mock
        private DeviceDetailsRepository deviceDetailsRepository;

        @Mock
        private AuditDetailsRepository auditDetailsRepository;

        @Mock
        private RkiKeysActionStatusRepository rkiKeysActionStatusRepository;

        @Mock
        private BulkJobService bulkJobService;

        @Mock(name = "bulkExecutor")
        private Executor bulkExecutor;

        @Mock
        private InaPayMessages messages;

        @InjectMocks
        private ScheduleRkiMngService scheduleRkiMngService;

        private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");

        @Test
        void testCreateScheduleRkiInfo() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(scheduledRkiKeysRepository.saveAll(any())).thenReturn(List.of(getScheduleRkiKeys()));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                scheduleRkiMngService.evaluate(request);
                ScheduleRkiResponse response = scheduleRkiMngService.createScheduleRkiInfo(request);
                assertNotNull(response);
                verify(scheduledRkiKeysRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
        }

        @Test
        void testCreateScheduleRkiBulkJob() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                List<SerialNumbersInfo> list = new ArrayList<>();
                for (int i = 0; i < 26; i++) {
                        SerialNumbersInfo info = new SerialNumbersInfo();
                        info.setSerialNumber("SN" + i);
                        list.add(info);
                }
                request.getScheduledRKIInfo().setSerialNumbersInfo(list);
                prepareMockJwt();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                                .jobId(UUID.randomUUID().toString())
                                .bulkJobType(BulkJobType.SCHEDULE_RKI)
                                .total(26)
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_RKI), eq(26))).thenReturn(mockJobStatus);

                ScheduleRkiResponse response = scheduleRkiMngService.createScheduleRkiInfo(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals(mockJobStatus.getJobId(), response.getBulkJobStatus().getJobId());
        }

        @Test
        void testAddScheduleRkiWithInvalidMerchantId() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_MERCHANT_ID, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoWithInvalidStoreId() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoWhenStoreIsNotAssociatedWithMerchant() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                StoreDetails storeDetails = getStoreDetails();
                storeDetails.setMerchantId(UUID.randomUUID());
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(storeDetails));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoWithInvalidSerialNumber() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                ScheduleRkiResponse response = scheduleRkiMngService.createScheduleRkiInfo(request);
                assertNotNull(response.getOutputData());
        }

        @Test
        void testCreateScheduleRkiInfoWithDeviceBlockStatus() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                DeviceDetails deviceDetails = getDeviceDetails();
                deviceDetails.setStatus(StatusType.BLOCK);
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(deviceDetails);
                ScheduleRkiResponse response = scheduleRkiMngService.createScheduleRkiInfo(request);
                assertNotNull(response.getOutputData());
        }

        @Test
        void testCreateScheduleRkiInfoWithAlreadyExists() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getStoreDetails()));
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledRkiKeysRepository.findAllByMerchantIdAndSerialNumber(any(), any()))
                                .thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
                ScheduleRkiResponse response = scheduleRkiMngService.createScheduleRkiInfo(request);
                assertNotNull(response);
        }

        @Test
        void testCreateScheduleRkiInfoThrowsMaxRkiLimitReached() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                MerchantDetails merchantDetails = getMerchantDetails();
                merchantDetails.setCurrentRkiCount(0);
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(merchantDetails));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(MAX_RKI_COUNT_LIMIT_REACHED, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoThrowsInvalidTimeFormatDueToSameTimes() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                ScheduledRKIInfo scheduledRKIInfo = request.getScheduledRKIInfo();
                scheduledRKIInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduledRKIInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setScheduledRKIInfo(scheduledRKIInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoThrowsInvalidValidFromDate() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                ScheduledRKIInfo scheduledRKIInfo = request.getScheduledRKIInfo();
                scheduledRKIInfo.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                scheduledRKIInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduledRKIInfo.setStatus(ScheduleStatus.CREATED);
                request.setScheduledRKIInfo(scheduledRKIInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoThrowsInvalidValidUpToDate() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                ScheduledRKIInfo scheduledRKIInfo = request.getScheduledRKIInfo();
                scheduledRKIInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                scheduledRKIInfo.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(formatter)));
                request.setScheduledRKIInfo(scheduledRKIInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_VALID_UP_TO_DATE, exception.getCode());
        }

        @Test
        void testCreateScheduleRkiInfoThrowsInvalidInvalidValidFromAndValidUpToDates() {
                CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
                ScheduledRKIInfo scheduledRKIInfo = request.getScheduledRKIInfo();
                scheduledRKIInfo.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(formatter)));
                scheduledRKIInfo.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(formatter)));
                request.setScheduledRKIInfo(scheduledRKIInfo);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.createScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, exception.getCode());
        }

        @Test
        void testFetchScheduleRkiByIdSuccess() {
                GetScheduledRKIRequest request = getGetScheduledRKIRequest();
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getScheduleRkiKeys()));
                ScheduleRkiResponse response = scheduleRkiMngService.selectScheduleRki(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleRkiByIdWithInvalidId() {
                GetScheduledRKIRequest request = getGetScheduledRKIRequest();
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.selectScheduleRki(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_RKI_ID, exception.getCode());
        }

        @Test
        void testUpdateScheduleRkiSuccess() {
                UpdateScheduledRkiRequest request = getUpdateScheduledRkiRequest();
                prepareMockJwt();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                ScheduleRkiKeys scheduleRkiKeys = getScheduleRkiKeys();
                scheduleRkiKeys.setRkiActionType(INJECT);
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(scheduleRkiKeys));
                when(scheduledRkiKeysRepository.save(any())).thenReturn(scheduleRkiKeys);
                ScheduleRkiResponse response = scheduleRkiMngService.updateScheduleRkiInfo(request);
                assertNotNull(response);
                verify(scheduledRkiKeysRepository).save(any(ScheduleRkiKeys.class));
                verify(auditDetailsRepository).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateScheduleRkiWithInvalidId() {
                UpdateScheduledRkiRequest request = getUpdateScheduledRkiRequest();
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.updateScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(INVALID_SCHEDULE_RKI_ID, exception.getCode());
        }

        @Test
        void testUpdateScheduleRkiThrowsNoChangeInScheduleConfigInfo() {
                UpdateScheduledRkiRequest request = getUpdateScheduledRkiRequest();
                ScheduleRkiKeys scheduleRki = getScheduleRkiKeys();
                scheduleRki.setRkiActionType(ROTATE);
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(scheduleRki));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.updateScheduleRkiInfo(request));
                assertNotNull(exception);
                assertEquals(NO_CHANGE_IN_SCHEDULE_RKI, exception.getCode());
        }

        @Test
        void testDeleteScheduleRkiSuccess() {
                DeleteScheduledRkiRequest request = getDeleteScheduledRkiRequest();
                prepareMockJwt();
                when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any()))
                                .thenReturn(Optional.of(getScheduleRkiKeys()));
                ScheduleRkiResponse response = scheduleRkiMngService.deleteScheduleRki(request);
                assertNotNull(response);
                verify(scheduledRkiKeysRepository).saveAll(any(List.class));
                verify(auditDetailsRepository).saveAll(any(List.class));
                assertTrue(response.getApiOutContext().getMessage().contains("Deleted"));
        }

        @Test
        void testDeleteScheduleRkiBulkJob() {
                DeleteScheduledRkiRequest request = getDeleteScheduledRkiRequest();
                List<BulkIdsInfo> ids = new ArrayList<>();
                for (int i = 0; i < 26; i++) {
                        BulkIdsInfo idInfo = new BulkIdsInfo();
                        idInfo.setId(UUID.randomUUID().toString());
                        ids.add(idInfo);
                }
                request.setScheduledRkiIds(ids);
                BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                                .jobId(UUID.randomUUID().toString())
                                .bulkJobType(BulkJobType.SCHEDULE_RKI)
                                .total(26)
                                .build();
                when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_RKI), eq(26))).thenReturn(mockJobStatus);

                ScheduleRkiResponse response = scheduleRkiMngService.deleteScheduleRki(request);
                assertNotNull(response);
                assertNotNull(response.getBulkJobStatus());
                assertEquals(mockJobStatus.getJobId(), response.getBulkJobStatus().getJobId());
        }

        @Test
        void testFetchAllScheduleRki() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                when(scheduledRkiKeysRepository.findAll()).thenReturn(List.of(getScheduleRkiKeys()));
                ScheduleRkiResponse response = scheduleRkiMngService.getAllScheduleRki(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testGetAllScheduleRkiWithPagination() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);
                when(scheduledRkiKeysRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getScheduleRkiKeys())));

                ScheduleRkiResponse response = scheduleRkiMngService.getAllScheduleRki(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(1, response.getPageDetails().getTotalElements());
        }

        @Test
        void testFetchScheduleRkiByStoreIdSuccess() {
                GetStoreAssociatedScheduledRKIRequest request = getGetStoreAssociatedScheduledRKIRequest();
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduledRkiKeysRepository.findByStoreId(any()))
                                .thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
                ScheduleRkiResponse response = scheduleRkiMngService.getAllStoreRelatedRkiKeys(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testGetAllStoreRelatedRkiKeysWithPagination() {
                GetStoreAssociatedScheduledRKIRequest request = getGetStoreAssociatedScheduledRKIRequest();
                request.setPageNumber(0);
                request.setPageSize(10);
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduledRkiKeysRepository.findAllByStoreIdAndIsDeletedFalse(any(), any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getScheduleRkiKeys())));

                ScheduleRkiResponse response = scheduleRkiMngService.getAllStoreRelatedRkiKeys(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(1, response.getPageDetails().getTotalElements());
        }

        @Test
        void testFetchScheduleRkiByStoreIdWithInvalidId() {
                GetStoreAssociatedScheduledRKIRequest request = getGetStoreAssociatedScheduledRKIRequest();
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.getAllStoreRelatedRkiKeys(request));
                assertNotNull(exception);
                assertEquals(INVALID_STORE_ID, exception.getCode());
        }

        @Test
        void testFetchScheduleRkiByStoreIdThrowsNotFound() {
                GetStoreAssociatedScheduledRKIRequest request = getGetStoreAssociatedScheduledRKIRequest();
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduledRkiKeysRepository.findByStoreId(any())).thenReturn(Optional.of(List.of()));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.getAllStoreRelatedRkiKeys(request));
                assertNotNull(exception);
                assertEquals(STORE_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND, exception.getCode());
        }

        @Test
        void testGetAllMerchantRelatedRkiKeysSuccess() {
                GetMerchantAssociatedScheduledRKIRequest request = getGetMerchantAssociatedScheduledRKIRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduledRkiKeysRepository.findByMerchantId(any()))
                                .thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
                ScheduleRkiResponse response = scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testGetAllMerchantRelatedRkiKeysWithPagination() {
                GetMerchantAssociatedScheduledRKIRequest request = getGetMerchantAssociatedScheduledRKIRequest();
                request.setPageNumber(0);
                request.setPageSize(10);
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(StoreDetails.class)));
                when(scheduledRkiKeysRepository.findAllByMerchantIdAndIsDeletedFalse(any(), any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getScheduleRkiKeys())));

                ScheduleRkiResponse response = scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(1, response.getPageDetails().getTotalElements());
        }

        @Test
        void testGetAllMerchantRelatedRkiKeysWithInvalidId() {
                GetMerchantAssociatedScheduledRKIRequest request = getGetMerchantAssociatedScheduledRKIRequest();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request));
                assertNotNull(exception);
                assertEquals(INVALID_MERCHANT_ID, exception.getCode());
        }

        @Test
        void testGetAllMerchantRelatedRkiKeysThrowsNotFound() {
                GetMerchantAssociatedScheduledRKIRequest request = getGetMerchantAssociatedScheduledRKIRequest();
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(mock(MerchantDetails.class)));
                when(scheduledRkiKeysRepository.findByMerchantId(any())).thenReturn(Optional.of(List.of()));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request));
                assertNotNull(exception);
                assertEquals(MERCHANT_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND, exception.getCode());
        }

        @Test
        void testFetchScheduleRkiForTerminalSuccess() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
                ScheduleRkiResponse response = scheduleRkiMngService.fetchBySerialNumber(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchScheduleRkiForTerminalWithInvalidSerialNumber() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.fetchBySerialNumber(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testFetchScheduleRkiForTerminalThrowsActiveStatusNotFound() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.fetchBySerialNumber(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testUpdateScheduleRkiAcknowledgementSuccess() {
                RkiScheduleAckRequest request = getRkiScheduleAckRequest();
                prepareMockJwt();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                when(merchantDetailsRepository.save(any())).thenReturn(getMerchantDetails());
                when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
                when(scheduledRkiKeysRepository.save(any())).thenReturn(getScheduleRkiKeys());
                when(rkiKeysActionStatusRepository.save(any())).thenReturn(getRkiKeysActionStatus());
                ScheduleRkiResponse response = scheduleRkiMngService.updateScheduleRkiAcknowledgement(request);
                assertNotNull(response);
                verify(scheduledRkiKeysRepository).save(any(ScheduleRkiKeys.class));
                verify(auditDetailsRepository, times(2)).save(any(AuditDetails.class));
        }

        @Test
        void testUpdateScheduleRkiAcknowledgementWithInvalidSerialNumber() {
                RkiScheduleAckRequest request = getRkiScheduleAckRequest();
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.updateScheduleRkiAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testUpdateScheduleRkiAcknowledgementThrowsActiveStatusNotFound() {
                RkiScheduleAckRequest request = getRkiScheduleAckRequest();
                prepareMockJwtForRoleBasedAccess();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(mock(DeviceDetails.class));
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.updateScheduleRkiAcknowledgement(request));
                assertNotNull(exception);
                assertEquals(ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND, exception.getCode());
        }

        @Test
        void testFetchAllRkiKeysActionStatus() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                when(rkiKeysActionStatusRepository.findAllByIsDeletedFalse(any(Pageable.class))).thenReturn(null);
                when(rkiKeysActionStatusRepository.findAllByIsDeletedFalse())
                                .thenReturn(List.of(getRkiKeysActionStatus()));
                ScheduleRkiResponse response = scheduleRkiMngService.fetchAllRkiKeysActionStatus(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testFetchAllRkiKeysActionStatusWithPagination() {
                PaginationRequest request = new PaginationRequest();
                request.setApiInContext(getApiInContext());
                request.setPageNumber(0);
                request.setPageSize(10);
                when(rkiKeysActionStatusRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                                .thenReturn(new PageImpl<>(List.of(getRkiKeysActionStatus())));

                ScheduleRkiResponse response = scheduleRkiMngService.fetchAllRkiKeysActionStatus(request);
                assertNotNull(response);
                assertNotNull(response.getPageDetails());
                assertEquals(1, response.getPageDetails().getTotalElements());
        }

        @Test
        void testGetMaxRkiCountLimit() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(getDeviceDetails());
                when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                                .thenReturn(Optional.of(getMerchantDetails()));
                ScheduleRkiResponse response = scheduleRkiMngService.getMaxRkiCountLimit(request);
                assertNotNull(response);
                assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        }

        @Test
        void testGetMaxRkiCountLimitThrowsInvalidDevice() {
                GetBySerialNumberRequest request = getGetBySerialNumberRequest();
                when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
                CommonValidationException exception = assertThrows(CommonValidationException.class,
                                () -> scheduleRkiMngService.getMaxRkiCountLimit(request));
                assertNotNull(exception);
                assertEquals(INVALID_DEVICE, exception.getCode());
        }

        @Test
        void testUpdateCurrentScheduleRKIsStatusToCancelDueToLimitReached() {
                UUID merchantId = UUID.randomUUID();
                String currentSerialNumber = "1111111111";

                ScheduleRkiKeys scheduleRkiKeysToCancel = getScheduleRkiKeys();
                scheduleRkiKeysToCancel.setMerchantId(merchantId);
                scheduleRkiKeysToCancel.setSerialNumber("2222222222");
                scheduleRkiKeysToCancel.setStatus(ScheduleStatus.ACTIVE);
                scheduleRkiKeysToCancel.setIsDeleted(false);

                ScheduleRkiKeys currentScheduleRkiKeys = getScheduleRkiKeys();
                currentScheduleRkiKeys.setMerchantId(merchantId);
                currentScheduleRkiKeys.setSerialNumber(currentSerialNumber);
                currentScheduleRkiKeys.setStatus(ScheduleStatus.ACTIVE);
                currentScheduleRkiKeys.setIsDeleted(false);

                prepareMockJwt();
                when(scheduledRkiKeysRepository.findByMerchantId(merchantId))
                                .thenReturn(Optional.of(List.of(scheduleRkiKeysToCancel, currentScheduleRkiKeys)));
                when(scheduledRkiKeysRepository.saveAll(anyList()))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                scheduleRkiMngService.updateCurrentScheduleRKIsStatusToCancelDueToLimitReached(merchantId,
                                currentSerialNumber);

                assertEquals(ScheduleStatus.CANCELED, scheduleRkiKeysToCancel.getStatus());
                assertEquals(ScheduleStatus.ACTIVE, currentScheduleRkiKeys.getStatus());
                verify(scheduledRkiKeysRepository).saveAll(anyList());
                verify(auditDetailsRepository).saveAll(anyList());
        }

    @Test
    void testBulkCreationDeletionAndPaginationEdgeBranches() {
        prepareMockJwt();
        when(messages.get(anyString())).thenReturn("msg");

        // 1. bulkScheduleRkiCreation with mixed items (failedReason pre-set, batch match, single fallback, missing) & outer catch
        CreateScheduledRkiRequest bulkCreateReq = getCreateScheduledRkiRequest();
        SerialNumbersInfo preFailed = new SerialNumbersInfo();
        preFailed.setSerialNumber("100001");
        preFailed.setFailedReason("dup");
        SerialNumbersInfo batchHit = new SerialNumbersInfo();
        batchHit.setSerialNumber("100002");
        SerialNumbersInfo singleFallback = new SerialNumbersInfo();
        singleFallback.setSerialNumber("100003");
        SerialNumbersInfo missing = new SerialNumbersInfo();
        missing.setSerialNumber("100004");
        bulkCreateReq.getScheduledRKIInfo().setSerialNumbersInfo(List.of(preFailed, batchHit, singleFallback, missing));

        DeviceDetails dBatch = getDeviceDetails();
        dBatch.setSerialNumber("100002");
        DeviceDetails dSingle = getDeviceDetails();
        dSingle.setSerialNumber("100003");
        when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false))).thenReturn(List.of(dBatch));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenAnswer(inv -> "100003".equals(inv.getArgument(0)) ? dSingle : null);
        when(scheduledRkiKeysRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        scheduleRkiMngService.bulkScheduleRkiCreation("job-rki-1", bulkCreateReq);
        verify(bulkJobService).markSuccess("job-rki-1", 2);
        verify(bulkJobService).markFailed("job-rki-1", 2);
        verify(bulkJobService).markCompleted(eq("job-rki-1"), any());

        bulkCreateReq.getScheduledRKIInfo().setMerchantId("not-a-uuid");
        scheduleRkiMngService.bulkScheduleRkiCreation("job-rki-err", bulkCreateReq);
        verify(bulkJobService).markCompleted(eq("job-rki-err"), any());

        // 2. deleteScheduleRki bulk threshold (>25) & bulkScheduleRkiDeletion edge items (null, preFailed, blank, bad-uuid, missing, valid)
        DeleteScheduledRkiRequest delReq = getDeleteScheduledRkiRequest();
        List<BulkIdsInfo> over25 = new ArrayList<>();
        for (int i = 0; i < 26; i++) {
            over25.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
        }
        delReq.setScheduledRkiIds(over25);
        when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_RKI), eq(26)))
                .thenReturn(BulkJobStatus.builder().jobId("job-del-26").build());
        assertEquals("job-del-26", scheduleRkiMngService.deleteScheduleRki(delReq).getBulkJobStatus().getJobId());

        UUID validId = UUID.randomUUID();
        ScheduleRkiKeys validRki = getScheduleRkiKeys();
        validRki.setId(validId);
        List<BulkIdsInfo> mixedIds = new ArrayList<>();
        mixedIds.add(new BulkIdsInfo("x", "already-failed"));
        mixedIds.add(new BulkIdsInfo(" ", null));
        mixedIds.add(new BulkIdsInfo("not-uuid", null));
        mixedIds.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
        mixedIds.add(new BulkIdsInfo(validId.toString(), null));
        delReq.setScheduledRkiIds(mixedIds);
        when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(validId)).thenReturn(Optional.of(validRki));
        scheduleRkiMngService.bulkScheduleRkiDeletion("job-del-mix", delReq);
        verify(bulkJobService).markSuccess("job-del-mix", 1);
        verify(bulkJobService).markFailed("job-del-mix", 4);

        delReq.setScheduledRkiIds(null);
        scheduleRkiMngService.bulkScheduleRkiDeletion("job-del-null", delReq);
        verify(bulkJobService).markCompleted(eq("job-del-null"), any());

        // 3. updateScheduleRkiInfo edge branches (no change, count<=0, missing merchant, ACTIVE + FCM)
        UpdateScheduledRkiRequest updReq = getUpdateScheduledRkiRequest();
        ScheduleRkiKeys existingRki = getScheduleRkiKeys();
        existingRki.setRkiActionType(updReq.getRkiActionType());
        when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existingRki));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.empty());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.updateScheduleRkiInfo(updReq)).getCode());

        MerchantDetails zeroRkiMerchant = getMerchantDetails();
        zeroRkiMerchant.setCurrentRkiCount(0);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(zeroRkiMerchant));
        assertEquals(MAX_RKI_COUNT_LIMIT_REACHED, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.updateScheduleRkiInfo(updReq)).getCode());

        MerchantDetails okMerchant = getMerchantDetails();
        okMerchant.setCurrentRkiCount(5);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(okMerchant));
        assertEquals(NO_CHANGE_IN_SCHEDULE_RKI, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.updateScheduleRkiInfo(updReq)).getCode());

        updReq.setEventSubType(com.ina.gtms.enums.EventSubType.RE_SCHEDULE);
        updReq.setStatus(ScheduleStatus.ACTIVE);
        DeviceDetails fcmDev = getDeviceDetails();
        fcmDev.setFcmAccessToken("tok-fcm");
        when(scheduledRkiKeysRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), eq(false))).thenReturn(fcmDev);
        assertNotNull(scheduleRkiMngService.updateScheduleRkiInfo(updReq));

        // 4. Pagination empty page with total > 0 + unpaged fallback + merchant filter + getMaxRkiCount BLOCK/missing merchant
        Pageable pg = org.springframework.data.domain.PageRequest.of(1, 10);
        var emptyNonZeroPage = new PageImpl<ScheduleRkiKeys>(java.util.Collections.emptyList(), pg, 5);
        GetStoreAssociatedScheduledRKIRequest storeReq = getGetStoreAssociatedScheduledRKIRequest();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(getStoreDetails()));
        when(scheduledRkiKeysRepository.findAllByStoreIdAndIsDeletedFalse(any(), any())).thenReturn(emptyNonZeroPage);
        assertTrue(((List<?>) scheduleRkiMngService.getAllStoreRelatedRkiKeys(storeReq).getOutputData()).isEmpty());

        GetMerchantAssociatedScheduledRKIRequest merchReq = getGetMerchantAssociatedScheduledRKIRequest();
        when(scheduledRkiKeysRepository.findAllByMerchantIdAndIsDeletedFalse(any(), any())).thenReturn(emptyNonZeroPage);
        assertTrue(((List<?>) scheduleRkiMngService.getAllMerchantRelatedRkiKeys(merchReq).getOutputData()).isEmpty());

        PaginationRequest pageReq = new PaginationRequest();
        pageReq.setApiInContext(getApiInContext());
        when(scheduledRkiKeysRepository.findAllByIsDeletedFalse(any())).thenReturn(emptyNonZeroPage);
        assertTrue(((List<?>) scheduleRkiMngService.getAllScheduleRki(pageReq).getOutputData()).isEmpty());

        MerchantDetails jwtMerch = getMerchantDetails();
        jwtMerch.setName("test-merchant-name");
        prepareMockJwtForMerchant(jwtMerch.getId());
        existingRki.setMerchantId(jwtMerch.getId());
        when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
        when(scheduledRkiKeysRepository.findAllByMerchantIdAndIsDeletedFalse(eq(jwtMerch.getId()), any())).thenReturn(null);
        when(scheduledRkiKeysRepository.findAll()).thenReturn(List.of(existingRki));
        assertNotNull(scheduleRkiMngService.getAllScheduleRki(pageReq));

        when(deviceDetailsRepository.findAllByMerchantId(jwtMerch.getId())).thenReturn(Optional.of(List.of(fcmDev)));
        when(rkiKeysActionStatusRepository.findAllBySerialNumberInAndIsDeletedFalse(anySet(), any())).thenReturn(null);
        when(rkiKeysActionStatusRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getRkiKeysActionStatus()));
        assertNotNull(scheduleRkiMngService.fetchAllRkiKeysActionStatus(pageReq));

        GetBySerialNumberRequest maxReq = getGetBySerialNumberRequest();
        DeviceDetails blockedDev = getDeviceDetails();
        blockedDev.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), eq(false))).thenReturn(blockedDev);
        assertEquals(DEVICE_BLOCKED, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.getMaxRkiCountLimit(maxReq)).getCode());

        blockedDev.setStatus(StatusType.ACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(blockedDev.getMerchantId(), false)).thenReturn(Optional.empty());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.getMaxRkiCountLimit(maxReq)).getCode());

        // 5. bulkScheduleRkiDeletion alien merchant catch + bulkCreation deep BLOCK/existing + ack RKI count limits
        UUID alienRkiId = UUID.randomUUID();
        ScheduleRkiKeys alienRki = getScheduleRkiKeys();
        alienRki.setId(alienRkiId);
        alienRki.setMerchantId(UUID.randomUUID());
        when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(alienRkiId)).thenReturn(Optional.of(alienRki));
        DeleteScheduledRkiRequest alienDel = getDeleteScheduledRkiRequest();
        alienDel.setScheduledRkiIds(List.of(new BulkIdsInfo(alienRkiId.toString(), null)));
        scheduleRkiMngService.bulkScheduleRkiDeletion("job-rki-alien", alienDel);
        verify(bulkJobService).markFailed("job-rki-alien", 1);

        // updateScheduleRkiAcknowledgement: INVALID_MERCHANT_ID, MAX_RKI_COUNT_LIMIT_REACHED, decrement to 0
        prepareMockJwtForRoleBasedAccess();
        RkiScheduleAckRequest ackReq = getRkiScheduleAckRequest();
        ackReq.setStatus(ScheduleStatus.COMPLETED);
        blockedDev.setStatus(StatusType.ACTIVE);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), eq(false))).thenReturn(blockedDev);
        ScheduleRkiKeys actRki = getScheduleRkiKeys();
        actRki.setStatus(ScheduleStatus.ACTIVE);
        actRki.setUpdatedTs(java.sql.Timestamp.from(java.time.Instant.now()));
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(List.of(actRki)));

        when(merchantDetailsRepository.findByIdAndIsDeleted(blockedDev.getMerchantId(), false)).thenReturn(Optional.empty());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.updateScheduleRkiAcknowledgement(ackReq)).getCode());

        MerchantDetails zeroRkiMerch = getMerchantDetails();
        zeroRkiMerch.setId(blockedDev.getMerchantId());
        zeroRkiMerch.setCurrentRkiCount(0);
        when(merchantDetailsRepository.findByIdAndIsDeleted(blockedDev.getMerchantId(), false)).thenReturn(Optional.of(zeroRkiMerch));
        assertEquals(MAX_RKI_COUNT_LIMIT_REACHED, assertThrows(CommonValidationException.class,
                () -> scheduleRkiMngService.updateScheduleRkiAcknowledgement(ackReq)).getCode());

        zeroRkiMerch.setCurrentRkiCount(1);
        when(merchantDetailsRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(scheduledRkiKeysRepository.findByMerchantId(blockedDev.getMerchantId())).thenReturn(Optional.of(List.of(actRki)));
        assertNotNull(scheduleRkiMngService.updateScheduleRkiAcknowledgement(ackReq));

        // Direct private batch edge branches (empty list, null item, blank id, missing id)
        List<BulkIdsInfo> sOut = new ArrayList<>();
        List<BulkIdsInfo> fOut = new ArrayList<>();
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleRkiMngService, "processDeleteScheduleRkiBatch",
                java.util.Collections.emptyList(), alienDel, sOut, fOut);
        UUID missUuid = UUID.randomUUID();
        when(scheduledRkiKeysRepository.findByIdAndIsDeletedFalse(missUuid)).thenReturn(Optional.empty());
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleRkiMngService, "processDeleteScheduleRkiBatch",
                java.util.Arrays.asList(null, new BulkIdsInfo(" ", null), new BulkIdsInfo(missUuid.toString(), null)),
                alienDel, sOut, fOut);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleRkiMngService, "processScheduleRkiBatch",
                java.util.Collections.emptyList(), getScheduledRKIInfo(), blockedDev.getMerchantId(),
                UUID.randomUUID(), getCreateScheduledRkiRequest(), new ArrayList<>(), new ArrayList<>());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
