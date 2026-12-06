package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.DeviceAction;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.scheduledeviceactions.*;
import com.ina.gtms.repository.*;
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
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import java.util.concurrent.Executor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ScheduleDeviceActionsServiceTest {

    @Mock
    private ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private StoreDetailsRepository storeDetailsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @Mock
    private BulkJobService bulkJobService;

    @Mock
    private Executor bulkExecutor;

    @InjectMocks
    private ScheduleDeviceActionsService scheduleDeviceActionsService;

    @Test
    void testAddScheduleDeviceActionsSuccessActiveWithFcm() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(scheduleDeviceActionsRepository.saveAll(any())).thenReturn(List.of(getScheduleDeviceActions()));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setFcmAccessToken("mock-fcm-token");
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        scheduleDeviceActionsService.evaluate(request);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).saveAll(any(List.class));
        verify(auditDetailsRepository).saveAll(any(List.class));
    }

    @Test
    void testAddScheduleDeviceActionsSuccessActiveWithoutFcm() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(scheduleDeviceActionsRepository.saveAll(any())).thenReturn(List.of(getScheduleDeviceActions()));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setFcmAccessToken(null);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).saveAll(any(List.class));
        verify(auditDetailsRepository).saveAll(any(List.class));
    }

    @Test
    void testAddScheduleDeviceActionsSuccessCreatedWithoutFcm() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        request.getScheduledDeviceActionsInfo().setStatus(ScheduleStatus.CREATED);
        request.getScheduledDeviceActionsInfo().setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.getScheduledDeviceActionsInfo().setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(scheduleDeviceActionsRepository.saveAll(any())).thenReturn(List.of(getScheduleDeviceActions()));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setFcmAccessToken(null);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).saveAll(any(List.class));
        verify(auditDetailsRepository).saveAll(any(List.class));
    }

    @Test
    void testAddScheduleDeviceActionsWithInvalidMerchantId() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsWithInvalidStoreId() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_STORE_ID, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsWhenStoreIsNotAssociatedWithMerchant() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        StoreDetails storeDetails = getStoreDetails();
        storeDetails.setMerchantId(UUID.randomUUID());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(storeDetails));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsWithInvalidSerialNumber() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testAddScheduleDeviceActionsWithDeviceBlockStatus() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response.getOutputData());
    }

    @Test
    void testAddScheduleDeviceActionsWithAlreadyExists() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());

        ScheduleDeviceActions deletedAction = getScheduleDeviceActions();
        deletedAction.setIsDeleted(true);
        ScheduleDeviceActions otherStoreAction = getScheduleDeviceActions();
        otherStoreAction.setStoreId(UUID.randomUUID());
        ScheduleDeviceActions matchingAction = getScheduleDeviceActions();

        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndSerialNumber(any(), any()))
                .thenReturn(Optional.of(List.of(deletedAction, otherStoreAction, matchingAction)));

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
    }

    @Test
    void testAddScheduleDeviceActionsWithInitialFailedReason() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        prepareMockJwt();
        SerialNumbersInfo failedInfo = new SerialNumbersInfo();
        failedInfo.setSerialNumber("invalid-serial");
        failedInfo.setFailedReason("Already Failed");
        request.getScheduledDeviceActionsInfo().setSerialNumbersInfo(List.of(failedInfo));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
    }

    @Test
    void testAddScheduleDeviceActionsThrowsInvalidTimeFormatDueToSameTimes() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        ScheduledDeviceActionsInfo info = request.getScheduledDeviceActionsInfo();
        info.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        info.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.setScheduledDeviceActionsInfo(info);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_TIME_FORMAT_DUE_TO_SAME_TIMES, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsThrowsInvalidValidFromDate() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        ScheduledDeviceActionsInfo info = request.getScheduledDeviceActionsInfo();
        info.setValidFrom(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        info.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        info.setStatus(ScheduleStatus.CREATED);
        request.setScheduledDeviceActionsInfo(info);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_VALID_FROM_DATE, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsThrowsInvalidValidUpToDate() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        ScheduledDeviceActionsInfo info = request.getScheduledDeviceActionsInfo();
        info.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        info.setValidUpTo(String.valueOf(LocalDateTime.now().minusDays(1).format(FORMATTER)));
        request.setScheduledDeviceActionsInfo(info);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_VALID_UP_TO_DATE, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsThrowsInvalidValidFromAndValidUpToDates() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        ScheduledDeviceActionsInfo info = request.getScheduledDeviceActionsInfo();
        info.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        info.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.setScheduledDeviceActionsInfo(info);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.addScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(VALID_UP_TO_DATE_BEFORE_THE_VALID_FROM_DATE, exception.getCode());
    }

    @Test
    void testFetchScheduleDeviceActionsByIdSuccess() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchScheduleDeviceActionsById(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleDeviceActionsByIdWithInvalidId() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.fetchScheduleDeviceActionsById(request));
        assertNotNull(exception);
        assertEquals(INVALID_SCHEDULE_DEVICE_ACTIONS_ID, exception.getCode());
    }

    @Test
    void testUpdateScheduleDeviceActionsSuccessActiveWithFcm() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        request.setDeviceAction(DeviceAction.SHUTDOWN);
        prepareMockJwt();
        DeviceDetails deviceDetails = mock(DeviceDetails.class);
        when(deviceDetails.getFcmAccessToken()).thenReturn("fcm-token");
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        ScheduleDeviceActions existing = getScheduleDeviceActions();
        existing.setDeviceAction(DeviceAction.REBOOT);
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existing));
        when(scheduleDeviceActionsRepository.save(any())).thenReturn(existing);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.updateScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).save(any(ScheduleDeviceActions.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdateScheduleDeviceActionsSuccessActiveWithoutFcm() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        request.setDeviceAction(DeviceAction.SHUTDOWN);
        prepareMockJwt();
        DeviceDetails deviceDetails = mock(DeviceDetails.class);
        when(deviceDetails.getFcmAccessToken()).thenReturn(null);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        ScheduleDeviceActions existing = getScheduleDeviceActions();
        existing.setDeviceAction(DeviceAction.REBOOT);
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existing));
        when(scheduleDeviceActionsRepository.save(any())).thenReturn(existing);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.updateScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).save(any(ScheduleDeviceActions.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdateScheduleDeviceActionsSuccessCreatedWithoutFcm() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        request.setStatus(ScheduleStatus.CREATED);
        request.setValidFrom(String.valueOf(LocalDateTime.now().plusDays(1).format(FORMATTER)));
        request.setValidUpTo(String.valueOf(LocalDateTime.now().plusDays(2).format(FORMATTER)));
        request.setDeviceAction(DeviceAction.SHUTDOWN);
        prepareMockJwt();
        ScheduleDeviceActions existing = getScheduleDeviceActions();
        existing.setDeviceAction(DeviceAction.REBOOT);
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existing));
        when(scheduleDeviceActionsRepository.save(any())).thenReturn(existing);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.updateScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).save(any(ScheduleDeviceActions.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdateScheduleDeviceActionsWithInvalidId() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.updateScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(INVALID_SCHEDULE_DEVICE_ACTIONS_ID, exception.getCode());
    }

    @Test
    void testUpdateScheduleDeviceActionsThrowsNoChangeInScheduleDeviceActionsList() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        prepareMockJwt();
        ScheduleDeviceActions existing = getScheduleDeviceActions();
        existing.setDeviceAction(DeviceAction.REBOOT);
        request.setDeviceAction(DeviceAction.REBOOT);
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any())).thenReturn(Optional.of(existing));

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.updateScheduleDeviceActions(request));
        assertNotNull(exception);
        assertEquals(NO_CHANGE_IN_SCHEDULE_DEVICE_ACTIONS, exception.getCode());
    }

    @Test
    void testDeleteScheduleDeviceActionsSuccess() {
        ScheduleDeviceActionsDeleteRequest request = getScheduleDeviceActionsDeleteRequest();
        prepareMockJwt();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).saveAll(any(List.class));
        verify(auditDetailsRepository).saveAll(any(List.class));
        assertTrue(response.getApiOutContext().getMessage().contains("Deleted"));
    }

    @Test
    void testDeleteScheduleDeviceActionsWithPreFailedInfo() {
        ScheduleDeviceActionsDeleteRequest request = getScheduleDeviceActionsDeleteRequest();
        BulkIdsInfo preFailed = new BulkIdsInfo("c0a80166-9a52-173f-819a-52d433d68889", "Pre-failed");
        BulkIdsInfo valid = new BulkIdsInfo(UUID.randomUUID().toString(), "");
        request.setScheduledDeviceActionsIds(List.of(preFailed, valid));
        prepareMockJwt();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
        assertNotNull(response);
    }

    @Test
    void testDeleteScheduleDeviceActionsWithInvalidId() {
        ScheduleDeviceActionsDeleteRequest request = getScheduleDeviceActionsDeleteRequest();
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.empty());
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository, never()).saveAll(anyList());
    }

    @Test
    void testDeleteScheduleDeviceActionsWhenMerchantValidationFails() {
        ScheduleDeviceActionsDeleteRequest request = getScheduleDeviceActionsDeleteRequest();
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(UUID.randomUUID());
        ScheduleDeviceActions action = getScheduleDeviceActions();
        action.setMerchantId(merchantId);
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(action));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository, never()).saveAll(anyList());
    }

    @Test
    void testFetchAllScheduleDeviceActionsWhenUserIsNotMerchant() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        prepareMockJwt();
        ScheduleDeviceActions activeAction = getScheduleDeviceActions();
        ScheduleDeviceActions deletedAction = getScheduleDeviceActions();
        deletedAction.setIsDeleted(true);
        when(scheduleDeviceActionsRepository.findAll()).thenReturn(List.of(activeAction, deletedAction));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchAllScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllScheduleDeviceActionsWhenUserIsMerchant() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        UUID merchantId = UUID.fromString("ac1f2eba-97bf-131a-8197-d4b9f0bb041f");
        prepareMockJwtForMerchant(merchantId);
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(eq(merchantId), anyBoolean())).thenReturn(Optional.of(merchantDetails));

        ScheduleDeviceActions ownAction = getScheduleDeviceActions();
        ownAction.setMerchantId(merchantId);
        ScheduleDeviceActions otherMerchantAction = getScheduleDeviceActions();
        otherMerchantAction.setMerchantId(UUID.randomUUID());
        ScheduleDeviceActions deletedAction = getScheduleDeviceActions();
        deletedAction.setIsDeleted(true);
        when(scheduleDeviceActionsRepository.findAll()).thenReturn(List.of(ownAction, otherMerchantAction, deletedAction));

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchAllScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleDeviceActionsByStoreIdSuccess() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getStoreDetails()));
        ScheduleDeviceActions activeAction = getScheduleDeviceActions();
        ScheduleDeviceActions deletedAction = getScheduleDeviceActions();
        deletedAction.setIsDeleted(true);
        when(scheduleDeviceActionsRepository.findByStoreId(any()))
                .thenReturn(Optional.of(List.of(activeAction, deletedAction)));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleDeviceActionsByStoreIdWithInvalidId() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request));
        assertNotNull(exception);
        assertEquals(INVALID_STORE_ID, exception.getCode());
    }

    @Test
    void testFetchScheduleDeviceActionsByStoreIdThrowsNotFound() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getStoreDetails()));
        when(scheduleDeviceActionsRepository.findByStoreId(any())).thenReturn(Optional.of(List.of()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request));
        assertNotNull(exception);
        assertEquals(STORE_ASSOCIATED_SCHEDULE_DEVICE_ACTIONS_NOT_FOUND, exception.getCode());
    }

    @Test
    void testUpdateScheduleDeviceActionsAcknowledgementSuccess() {
        CommonScheduleAckRequest request = getCommonScheduleAckRequest();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(mock(DeviceDetails.class));
        ScheduleDeviceActions activeAction = getScheduleDeviceActions();
        activeAction.setStatus(ScheduleStatus.ACTIVE);
        when(scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(List.of(activeAction)));
        when(scheduleDeviceActionsRepository.save(any())).thenReturn(activeAction);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.updateScheduleDeviceActionsAcknowledgement(request);
        assertNotNull(response);
        verify(scheduleDeviceActionsRepository).save(any(ScheduleDeviceActions.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testUpdateScheduleDeviceActionsAcknowledgementWithInvalidDevice() {
        CommonScheduleAckRequest request = getCommonScheduleAckRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.updateScheduleDeviceActionsAcknowledgement(request));
        assertNotNull(exception);
        assertEquals(INVALID_DEVICE, exception.getCode());
    }

    @Test
    void testUpdateScheduleDeviceActionsAcknowledgementThrowsActiveStatusNotFound() {
        CommonScheduleAckRequest request = getCommonScheduleAckRequest();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(mock(DeviceDetails.class));
        when(scheduleDeviceActionsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(List.of()));

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> scheduleDeviceActionsService.updateScheduleDeviceActionsAcknowledgement(request));
        assertNotNull(exception);
        assertEquals(ACTIVE_STATUS_SCHEDULE_DEVICE_ACTIONS_ARE_NOT_FOUND, exception.getCode());
    }

    @Test
    void testAddScheduleDeviceActionsBulkJobTriggered() {
        prepareMockJwt();
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        List<SerialNumbersInfo> list = new java.util.ArrayList<>();
        for (int i = 0; i < 28; i++) {
            SerialNumbersInfo info = new SerialNumbersInfo();
            info.setSerialNumber(String.valueOf(100000 + i));
            list.add(info);
        }
        request.getScheduledDeviceActionsInfo().setSerialNumbersInfo(list);

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));

        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("mock-actions-job-id")
                .bulkJobType(BulkJobType.SCHEDULE_DEVICE_ACTIONS)
                .total(28)
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_DEVICE_ACTIONS), eq(28))).thenReturn(mockStatus);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.addScheduleDeviceActions(request);
        assertNotNull(response);
        assertNotNull(response.getBulkJobStatus());
        assertEquals("mock-actions-job-id", response.getBulkJobStatus().getJobId());
        verify(bulkJobService).createJob(eq(BulkJobType.SCHEDULE_DEVICE_ACTIONS), eq(28));
    }

    @Test
    void testBulkScheduleDeviceActionsCreationAsyncExecution() {
        prepareMockJwt();
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        List<SerialNumbersInfo> list = new java.util.ArrayList<>();
        for (int i = 0; i < 30; i++) {
            SerialNumbersInfo info = new SerialNumbersInfo();
            info.setSerialNumber(String.valueOf(100000 + i));
            list.add(info);
        }
        request.getScheduledDeviceActionsInfo().setSerialNumbersInfo(list);

        when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(any(), anyBoolean()))
                .thenReturn(java.util.Collections.emptyList());
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(getDeviceDetails());
        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(any(), any(), any()))
                .thenReturn(java.util.Collections.emptyList());
        when(scheduleDeviceActionsRepository.saveAll(any())).thenReturn(java.util.Collections.emptyList());

        scheduleDeviceActionsService.bulkScheduleDeviceActionsCreation("job-act-123", request);

        verify(bulkJobService).markCompleted(eq("job-act-123"), any());
    }

    @Test
    void testFetchAllScheduleDeviceActionsWithPagination() {
        prepareMockJwt();
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(10);

        ScheduleDeviceActions actions = getScheduleDeviceActions();
        PageImpl<ScheduleDeviceActions> page = new PageImpl<>(List.of(actions), PageRequest.of(0, 10), 1);

        when(scheduleDeviceActionsRepository.findAllByIsDeletedFalse(any(Pageable.class)))
                .thenReturn(page);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchAllScheduleDeviceActions(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        assertEquals(0, response.getPageDetails().getPageNumber());
        assertEquals(10, response.getPageDetails().getPageSize());
        assertEquals(1L, response.getPageDetails().getTotalElements());
    }

    @Test
    void testFetchScheduleDeviceActionsByStoreIdWithPagination() {
        prepareMockJwt();
        ScheduleDeviceActionsGetRequest request = new ScheduleDeviceActionsGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setPageNumber(0);
        request.setPageSize(5);

        UUID storeId = request.getGtmsCommonRequest().getId();
        StoreDetails store = getStoreDetails();
        when(storeDetailsRepository.findByIdAndIsDeleted(eq(storeId), eq(Boolean.FALSE)))
                .thenReturn(Optional.of(store));

        ScheduleDeviceActions actions = getScheduleDeviceActions();
        PageImpl<ScheduleDeviceActions> page = new PageImpl<>(List.of(actions), PageRequest.of(0, 5), 1);

        when(scheduleDeviceActionsRepository.findAllByStoreIdAndIsDeletedFalse(eq(storeId), any(Pageable.class)))
                .thenReturn(page);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        assertEquals(0, response.getPageDetails().getPageNumber());
        assertEquals(5, response.getPageDetails().getPageSize());
        assertEquals(1L, response.getPageDetails().getTotalElements());
    }

    @Test
    void testDeleteScheduleDeviceActionsBulkJobAsync() {
        prepareMockJwt();
        ScheduleDeviceActionsDeleteRequest request = new ScheduleDeviceActionsDeleteRequest();
        request.setApiInContext(getApiInContext());
        List<BulkIdsInfo> ids = new ArrayList<>();
        for (int i = 0; i < 26; i++) {
            ids.add(new BulkIdsInfo(UUID.randomUUID().toString(), null));
        }
        request.setScheduledDeviceActionsIds(ids);

        BulkJobStatus mockJobStatus = BulkJobStatus.builder()
                .jobId("test-delete-action-job-id")
                .bulkJobType(BulkJobType.SCHEDULE_DEVICE_ACTIONS)
                .total(26)
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(eq(BulkJobType.SCHEDULE_DEVICE_ACTIONS), eq(26)))
                .thenReturn(mockJobStatus);

        ScheduleDeviceActionsResponse response = scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
        assertNotNull(response);
        assertNotNull(response.getBulkJobStatus());
        assertEquals("test-delete-action-job-id", response.getBulkJobStatus().getJobId());
        verify(bulkJobService).createJob(BulkJobType.SCHEDULE_DEVICE_ACTIONS, 26);
    }

    @Test
    void testBulkScheduleDeviceActionsDeletion() {
        prepareMockJwt();
        ScheduleDeviceActionsDeleteRequest request = new ScheduleDeviceActionsDeleteRequest();
        request.setApiInContext(getApiInContext());
        request.setEventType(EventType.SCHEDULEDEVICEACTIONS);
        request.setEventSubType(EventSubType.DELETE);
        List<BulkIdsInfo> ids = new ArrayList<>();
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        ids.add(new BulkIdsInfo(id1.toString(), null));
        ids.add(new BulkIdsInfo(id2.toString(), null));
        request.setScheduledDeviceActionsIds(ids);

        ScheduleDeviceActions actions = new ScheduleDeviceActions();
        actions.setId(id1);
        actions.setMerchantId(UUID.randomUUID());
        actions.setIsDeleted(false);

        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(id1))
                .thenReturn(Optional.of(actions));
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(id2))
                .thenReturn(Optional.empty());
        when(messages.get(anyString())).thenReturn("Invalid id");

        scheduleDeviceActionsService.bulkScheduleDeviceActionsDeletion("test-action-job-id", request);

        verify(bulkJobService).markSuccess(eq("test-action-job-id"), eq(1));
        verify(bulkJobService).markFailed(eq("test-action-job-id"), eq(1));
        verify(bulkJobService).markCompleted(eq("test-action-job-id"), any());
    }

    @Test
    void testBulkCreationDeletionAndPaginationEdgeBranches() {
        prepareMockJwt();
        when(messages.get(anyString())).thenReturn("msg");

        ScheduleDeviceActionsCreateRequest createReq = getScheduleDeviceActionsCreateRequest();
        SerialNumbersInfo preFailed = new SerialNumbersInfo();
        preFailed.setSerialNumber("100001");
        preFailed.setFailedReason("dup");
        SerialNumbersInfo batchHit = new SerialNumbersInfo();
        batchHit.setSerialNumber("100002");
        SerialNumbersInfo singleFallback = new SerialNumbersInfo();
        singleFallback.setSerialNumber("100003");
        SerialNumbersInfo missing = new SerialNumbersInfo();
        missing.setSerialNumber("100004");
        createReq.getScheduledDeviceActionsInfo().setSerialNumbersInfo(List.of(preFailed, batchHit, singleFallback, missing));

        DeviceDetails dBatch = getDeviceDetails();
        dBatch.setSerialNumber("100002");
        DeviceDetails dSingle = getDeviceDetails();
        dSingle.setSerialNumber("100003");
        when(deviceDetailsRepository.findAllBySerialNumberInAndIsDeleted(anyList(), eq(false))).thenReturn(List.of(dBatch));
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenAnswer(inv -> "100003".equals(inv.getArgument(0)) ? dSingle : null);
        when(scheduleDeviceActionsRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        scheduleDeviceActionsService.bulkScheduleDeviceActionsCreation("job-act-1", createReq);
        verify(bulkJobService).markSuccess("job-act-1", 2);
        verify(bulkJobService).markFailed("job-act-1", 2);
        verify(bulkJobService).markCompleted(eq("job-act-1"), any());

        createReq.getScheduledDeviceActionsInfo().setMerchantId("bad-uuid");
        scheduleDeviceActionsService.bulkScheduleDeviceActionsCreation("job-act-err", createReq);
        verify(bulkJobService).markCompleted(eq("job-act-err"), any());

        // Deletion edge branches
        ScheduleDeviceActionsDeleteRequest delReq = new ScheduleDeviceActionsDeleteRequest();
        delReq.setApiInContext(getApiInContext());
        delReq.setEventType(EventType.SCHEDULEDEVICEACTIONS);
        delReq.setEventSubType(EventSubType.DELETE);
        List<BulkIdsInfo> mixed = new ArrayList<>();
        mixed.add(new BulkIdsInfo("x", "pre-fail"));
        mixed.add(new BulkIdsInfo(" ", null));
        mixed.add(new BulkIdsInfo("not-uuid", null));
        delReq.setScheduledDeviceActionsIds(mixed);
        scheduleDeviceActionsService.bulkScheduleDeviceActionsDeletion("job-act-del-mix", delReq);
        verify(bulkJobService).markFailed("job-act-del-mix", 3);

        delReq.setScheduledDeviceActionsIds(null);
        scheduleDeviceActionsService.bulkScheduleDeviceActionsDeletion("job-act-del-null", delReq);
        verify(bulkJobService).markCompleted(eq("job-act-del-null"), any());

        // Pagination empty total>0 + merchant role filter
        PaginationRequest pReq = new PaginationRequest();
        pReq.setApiInContext(getApiInContext());
        Pageable pg = PageRequest.of(1, 10);
        var emptyPage = new PageImpl<ScheduleDeviceActions>(java.util.Collections.emptyList(), pg, 4);
        when(scheduleDeviceActionsRepository.findAllByIsDeletedFalse(any())).thenReturn(emptyPage);
        assertTrue(((List<?>) scheduleDeviceActionsService.fetchAllScheduleDeviceActions(pReq).getOutputData()).isEmpty());

        MerchantDetails jwtMerch = getMerchantDetails();
        jwtMerch.setName("test-merchant-name");
        prepareMockJwtForMerchant(jwtMerch.getId());
        when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndIsDeletedFalse(eq(jwtMerch.getId()), any())).thenReturn(null);
        ScheduleDeviceActions sda = getScheduleDeviceActions();
        sda.setMerchantId(jwtMerch.getId());
        when(scheduleDeviceActionsRepository.findAll()).thenReturn(List.of(sda));
        assertEquals(1, ((List<?>) scheduleDeviceActionsService.fetchAllScheduleDeviceActions(pReq).getOutputData()).size());

        prepareMockJwtForRoleBasedAccess();
        ScheduleDeviceActionsGetRequest storeReq = getScheduleDeviceActionsGetRequest();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(getStoreDetails()));
        when(scheduleDeviceActionsRepository.findAllByStoreIdAndIsDeletedFalse(any(), any())).thenReturn(emptyPage);
        assertTrue(((List<?>) scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(storeReq).getOutputData()).isEmpty());

        // Deep batch branches: ACTIVE+FCM, BLOCK, batch existing hit, single fallback hit + delete exception
        ScheduleDeviceActionsCreateRequest activeCreate = getScheduleDeviceActionsCreateRequest();
        activeCreate.getScheduledDeviceActionsInfo().setStatus(ScheduleStatus.ACTIVE);
        SerialNumbersInfo sOk = new SerialNumbersInfo("200001", null);
        SerialNumbersInfo sBlk = new SerialNumbersInfo("200002", null);
        SerialNumbersInfo sExist = new SerialNumbersInfo("200003", null);
        activeCreate.getScheduledDeviceActionsInfo().setSerialNumbersInfo(List.of(sOk, sBlk, sExist));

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
        ScheduleDeviceActions existRec = getScheduleDeviceActions();
        existRec.setSerialNumber("200003");
        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                any(), any(), anyList())).thenReturn(List.of(existRec));
        when(scheduleDeviceActionsRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        scheduleDeviceActionsService.bulkScheduleDeviceActionsCreation("job-act-deep-1", activeCreate);
        verify(bulkJobService).markSuccess("job-act-deep-1", 1);

        activeCreate.getScheduledDeviceActionsInfo().setSerialNumbersInfo(List.of(new SerialNumbersInfo("200003", null)));
        UUID storeUuid = UUID.fromString(activeCreate.getScheduledDeviceActionsInfo().getStoreId());
        ScheduleDeviceActions fbRec = getScheduleDeviceActions();
        fbRec.setIsDeleted(false);
        fbRec.setStoreId(storeUuid);
        fbRec.setSerialNumber(null);
        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(
                any(), any(), anyList())).thenReturn(java.util.Collections.emptyList());
        when(scheduleDeviceActionsRepository.findAllByMerchantIdAndSerialNumber(any(), eq("200003")))
                .thenReturn(Optional.of(List.of(fbRec)));
        scheduleDeviceActionsService.bulkScheduleDeviceActionsCreation("job-act-deep-2", activeCreate);
        verify(bulkJobService).markCompleted(eq("job-act-deep-2"), any());

        // Deletion with valid UUID belonging to another merchant -> catches in processDeleteBatch
        UUID alienRecId = UUID.randomUUID();
        ScheduleDeviceActions alienRec = getScheduleDeviceActions();
        alienRec.setId(alienRecId);
        alienRec.setMerchantId(UUID.randomUUID());
        prepareMockJwtForMerchant(jwtMerch.getId());
        when(scheduleDeviceActionsRepository.findByIdAndIsDeletedFalse(alienRecId)).thenReturn(Optional.of(alienRec));
        delReq.setScheduledDeviceActionsIds(List.of(new BulkIdsInfo(alienRecId.toString(), null)));
        scheduleDeviceActionsService.bulkScheduleDeviceActionsDeletion("job-act-alien", delReq);
        verify(bulkJobService).markFailed("job-act-alien", 1);

        List<BulkIdsInfo> sOut = new ArrayList<>();
        List<BulkIdsInfo> fOut = new ArrayList<>();
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleDeviceActionsService, "processDeleteScheduleDeviceActionsBatch",
                java.util.Collections.emptyList(), delReq, sOut, fOut);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleDeviceActionsService, "processDeleteScheduleDeviceActionsBatch",
                java.util.Arrays.asList(null, new BulkIdsInfo(" ", null)), delReq, sOut, fOut);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                scheduleDeviceActionsService, "processScheduleDeviceActionsBatch",
                java.util.Collections.emptyList(), activeCreate.getScheduledDeviceActionsInfo(),
                UUID.randomUUID(), UUID.randomUUID(), activeCreate, new ArrayList<>(), new ArrayList<>());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
