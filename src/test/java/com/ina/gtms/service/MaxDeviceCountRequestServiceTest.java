package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.MaxDeviceCountRequestDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.enums.ModuleType;
import com.ina.gtms.enums.ScheduleStatus;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.model.device.DeviceTxnRequest;
import com.ina.gtms.model.maxdevicecountrequest.ApproveOrRejectRequest;
import com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountRequestResponse;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountUpdateRequest;
import com.ina.gtms.model.maxdevicecountrequest.UpdateStoreMaxDeviceCountRequest;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.MaxDeviceCountRequestRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.ScheduledRkiKeysRepository;
import com.ina.gtms.repository.ScheduledParameterDetailsRepository;
import com.ina.common.constants.AppErrorConstants;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import java.util.concurrent.Executor;
import org.mockito.MockedStatic;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getMaxDeviceCountRequestDetails;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import com.ina.gtms.entity.DeviceDetails;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class MaxDeviceCountRequestServiceTest {

    @Mock
    MaxDeviceCountRequestRepository maxDeviceCountRequestRepository;

    @Mock
    MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    StoreDetailsRepository storeDetailsRepository;

    @Mock
    AuditDetailsRepository auditDetailsRepository;

    @Mock
    DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Mock
    SchedulePackageFilesRepository schedulePackageFilesRepository;

    @Mock
    ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    @Mock
    ExecutorService executorService;

    @Mock
    DeviceMngServiceHelper deviceMngServiceHelper;

    @Mock
    BulkJobService bulkJobService;

    @Mock
    Executor bulkExecutor;

    @Mock
    InaPayMessages messages;

    @InjectMocks
    @Spy
    MaxDeviceCountRequestService maxDeviceCountRequestService;

    @BeforeEach
    void setUp() {
        prepareMockJwt();
        lenient().doAnswer(invocation -> {
            Runnable runnable = invocation.getArgument(0);
            runnable.run();
            return null;
        }).when(executorService).execute(any(Runnable.class));
    }

    @Test
    void testMaxDeviceCountUpdateWhenModuleIsMerchant(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        when(maxDeviceCountRequestRepository.save(any())).thenReturn(getMaxDeviceCountRequestDetails());
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.maxDeviceCountUpdate(request);
        assertNotNull(response);
        verify(maxDeviceCountRequestRepository).save(any(MaxDeviceCountRequestDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testMaxDeviceCountUpdateWhenModuleIsStore(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        request.setModuleType(ModuleType.STORE);
        request.setRequestedDeviceMaxCount("12");
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        when(maxDeviceCountRequestRepository.save(any())).thenReturn(getMaxDeviceCountRequestDetails());
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.maxDeviceCountUpdate(request);
        assertNotNull(response);
        verify(maxDeviceCountRequestRepository).save(any(MaxDeviceCountRequestDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testMaxDeviceCountUpdateToDecrease(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        request.setRequestedDeviceMaxCount("5");
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        when(maxDeviceCountRequestRepository.save(any())).thenReturn(getMaxDeviceCountRequestDetails());
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.maxDeviceCountUpdate(request);
        assertNotNull(response);
        verify(maxDeviceCountRequestRepository).save(any(MaxDeviceCountRequestDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testMaxDeviceCountUpdateToDecreaseThrowsException(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        request.setRequestedDeviceMaxCount("5");
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setCurrentDeviceCount(1);
        prepareMockJwtForRoleBasedAccess();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(request));
        assertNotNull(exception);
        assertEquals(REQUESTED_DECREASE_NOT_ALLOWED,exception.getCode());
    }


    @Test
    void testMaxDeviceCountUpdateThrowsPendingRequestAlreadyExists(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.of(getMaxDeviceCountRequestDetails()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(request));
        assertNotNull(exception);
        assertEquals(DEVICE_PENDING_REQUEST_ALREADY_EXISTS,exception.getCode());
    }

    @Test
    void testMaxDeviceCountUpdateThrowsMerchantNotExists(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(request));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID,exception.getCode());
    }

    @Test
    void testMaxDeviceCountUpdateThrowsRequestCountNotEqualsToExistingCount(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        request.setRequestedDeviceMaxCount("10");
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(request));
        assertNotNull(exception);
        assertEquals(REQUESTED_COUNT_NOT_EQUAL_TO_CURRENT_COUNT,exception.getCode());
    }

    @Test
    void testDeleteDevice(){
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(getScheduledParameterDetailsList(ScheduleStatus.CREATED)));
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(Optional.of(List.of(getScheduleConfigFiles())));
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(Optional.of(List.of(getSchedulePackageFiles())));
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(Optional.of(List.of(getScheduleRkiKeys())));
        maxDeviceCountRequestService.deleteDevice(getDeviceDetails());
        verify(deviceDetailsRepository).save(any());
        verify(auditDetailsRepository).saveAll(anyList());
    }

    @Test
    void testFetchAllMaxDeviceCountRequests(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxDeviceCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxDeviceCountRequestDetails()));
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
        assertNotNull(response.getPageDetails());
    }

    @Test
    void testFetchAllMaxDeviceCountRequestsWithPagination() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        request.setPageNumber(0);
        request.setPageSize(5);
        when(maxDeviceCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxDeviceCountRequestDetails()));
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(request);
        assertNotNull(response);
        assertNotNull(response.getPageDetails());
        assertEquals(1, response.getPageDetails().getTotalElements());
    }

    @Test
    void testFetchAllPendingMaxDeviceCountRequests(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxDeviceCountRequestRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getMaxDeviceCountRequestDetails()));
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.fetchAllPendingMaxDeviceCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequestWhenModuleIsMerchant(){
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        when(maxDeviceCountRequestRepository
                .findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.of(getMaxDeviceCountRequestDetails()));
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(merchantDetailsRepository.save(any())).thenReturn(getMerchantDetails());
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequestWhenModuleIsStore(){
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        MaxDeviceCountRequestDetails maxDeviceCountRequestDetails = getMaxDeviceCountRequestDetails();
        maxDeviceCountRequestDetails.setModuleType(ModuleType.STORE);
        when(maxDeviceCountRequestRepository
                .findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.of(maxDeviceCountRequestDetails));
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(merchantDetailsRepository.save(any())).thenReturn(getMerchantDetails());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(storeDetailsRepository.save(any())).thenReturn(getStoreDetails());
        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(),response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequestThrowsInvalidId(){
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        MaxDeviceCountRequestDetails maxDeviceCountRequestDetails = getMaxDeviceCountRequestDetails();
        maxDeviceCountRequestDetails.setModuleType(ModuleType.STORE);
        when(maxDeviceCountRequestRepository
                .findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request));
        assertNotNull(exception);
        assertEquals(INVALID_MAX_DEVICE_COUNT_REQUEST_ID,exception.getCode());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequestThrowsRequestCountNotPermitted(){
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        MaxDeviceCountRequestDetails maxDeviceCountRequestDetails = getMaxDeviceCountRequestDetails();
        maxDeviceCountRequestDetails.setModuleType(ModuleType.STORE);
        maxDeviceCountRequestDetails.setRequestedDeviceMaxCount(30);
        when(maxDeviceCountRequestRepository
                .findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(),any())).thenReturn(Optional.of(maxDeviceCountRequestDetails));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request));
        assertNotNull(exception);
        assertEquals(REQUESTED_COUNT_NOT_PERMITTED_MERCHANT,exception.getCode());
    }

    @Test
    void testProcessBulkDeleteDevicesToReduceMaxDeviceCountCreatesJob() {
        CommonDeviceListRequest request = getCommonDeviceListRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-reduce-job-id")
                .total(request.getSerialNumbersInfo().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = maxDeviceCountRequestService.processBulkDeleteDevicesToReduceMaxDeviceCount(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    @Test
    void testBulkDeviceDeletionSuccess() {
        CommonDeviceListRequest request = new CommonDeviceListRequest();
        request.setSerialNumbersInfo(List.of(new SerialNumbersInfo("123456", "")));
        request.setApiInContext(getApiInContext());

        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        DeviceTxnRequest txnReq = new DeviceTxnRequest();
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(txnReq);
        ActualTxnObjectResponse dts = new ActualTxnObjectResponse();
        ApiOutContext outContext = new ApiOutContext();
        outContext.setCode(AppErrorConstants.SUCCESS_CODE);
        dts.setApiOutContext(outContext);
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(dts);
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));

        maxDeviceCountRequestService.bulkDeviceDeletion("test-worker-job-id", request);

        verify(deviceDetailsRepository).save(any());
        verify(bulkJobService).markSuccess(anyString(), anyInt());
    }

    @Test
    void testBulkDeviceDeletionWithNullDevice() {
        CommonDeviceListRequest request = new CommonDeviceListRequest();
        request.setSerialNumbersInfo(List.of(new SerialNumbersInfo("999999", "")));
        request.setApiInContext(getApiInContext());

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);

        maxDeviceCountRequestService.bulkDeviceDeletion("test-null-worker-job-id", request);

        verify(bulkJobService).markFailed(anyString(), anyInt());
        verify(deviceDetailsRepository, never()).save(any());
    }

    @Test
    void testProcessBulkUpdateStoresToReduceMaxDeviceCountCreatesJob() {
        UpdateStoreMaxDeviceCountRequest request = getUpdateStoreMaxDeviceCountRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-store-reduce-job-id")
                .total(request.getBulkStoreIdsInfoList().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = maxDeviceCountRequestService.processBulkUpdateStoresToReduceMaxDeviceCount(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    @Test
    void testBulkStoreUpdateSuccess() {
        UpdateStoreMaxDeviceCountRequest request = getUpdateStoreMaxDeviceCountRequest();
        doNothing().when(maxDeviceCountRequestService).updateMaxDeviceCount(anyString(), any());

        maxDeviceCountRequestService.bulkStoreUpdate("test-store-worker-job-id", request);

        verify(bulkJobService).markSuccess(anyString(), anyInt());
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testBulkStoreUpdateWithException() {
        UpdateStoreMaxDeviceCountRequest request = getUpdateStoreMaxDeviceCountRequest();
        doThrow(new RuntimeException("Update failed")).when(maxDeviceCountRequestService).updateMaxDeviceCount(anyString(), any());

        maxDeviceCountRequestService.bulkStoreUpdate("test-store-worker-fail-id", request);

        verify(bulkJobService).markFailed(anyString(), anyInt());
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequestRejected() {
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        request.setIsApproved("false");
        MaxDeviceCountRequestDetails details = getMaxDeviceCountRequestDetails();
        when(maxDeviceCountRequestRepository
                .findByIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any())).thenReturn(Optional.of(details));
        prepareMockJwt();

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request);
        assertNotNull(response);
    }

    @Test
    void testMaxDeviceCountUpdatePendingAlreadyExists() {
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        when(maxDeviceCountRequestRepository
                .findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.of(getMaxDeviceCountRequestDetails()));

        assertThrows(CommonValidationException.class, () -> maxDeviceCountRequestService.maxDeviceCountUpdate(request));
    }

    @Test
    void testDeleteDeviceDirect() {
        DeviceDetails deviceDetails = getDeviceDetails();
        prepareMockJwt();
        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(getDeviceDetails());
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");

            maxDeviceCountRequestService.deleteDevice(deviceDetails);
            verify(deviceDetailsRepository).save(any(DeviceDetails.class));
            verify(auditDetailsRepository).save(any(AuditDetails.class));
        }
    }

    @Test
    void testFetchAllMaxDeviceCountRequestsAsMerchant() {
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        UUID merchantId = UUID.randomUUID();
        prepareMockJwtForMerchant(merchantId);

        MaxDeviceCountRequestDetails reqMerchant = getMaxDeviceCountRequestDetails();
        reqMerchant.setModuleType(ModuleType.MERCHANT);
        reqMerchant.setModuleId(merchantId);

        MaxDeviceCountRequestDetails reqStore = getMaxDeviceCountRequestDetails();
        reqStore.setModuleType(ModuleType.STORE);
        UUID storeId = UUID.randomUUID();
        reqStore.setModuleId(storeId);

        MaxDeviceCountRequestDetails reqNull = getMaxDeviceCountRequestDetails();
        reqNull.setModuleType(null);

        when(maxDeviceCountRequestRepository.findAllByIsDeletedFalse())
                .thenReturn(List.of(reqMerchant, reqStore, reqNull));

        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(merchantDetails));

        StoreDetails storeDetails = getStoreDetails();
        storeDetails.setMerchantId(merchantId);
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(storeDetails));

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(request);
        assertNotNull(response);
    }

    @Test
    void testUpdateMaxDeviceCountStoreIncrease() {
        prepareMockJwt();
        UUID storeId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();

        MaxDeviceCountRequestDetails reqDetails = new MaxDeviceCountRequestDetails();
        reqDetails.setModuleType(ModuleType.STORE);
        reqDetails.setModuleId(storeId);
        reqDetails.setRequestedDeviceMaxCount(15);

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setMaxDeviceCount(10);
        store.setCurrentDeviceCount(5);

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setMaxDeviceCount(50);
        merchant.setCurrentDeviceCount(20);

        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));
        when(merchantDetailsRepository.save(any())).thenReturn(merchant);
        when(storeDetailsRepository.save(any())).thenReturn(store);
        when(auditDetailsRepository.save(any())).thenReturn(new AuditDetails());

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenAnswer(inv -> {
                Class<?> clz = inv.getArgument(0);
                if (clz == StoreDetails.class) {
                    return store;
                }
                return merchant;
            });
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");

            maxDeviceCountRequestService.updateMaxDeviceCount("ref-123", reqDetails);
            verify(storeDetailsRepository).save(any(StoreDetails.class));
            verify(merchantDetailsRepository).save(any(MerchantDetails.class));
        }
    }

    @Test
    void testUpdateMaxDeviceCountStoreDecrease() {
        prepareMockJwt();
        UUID storeId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();

        MaxDeviceCountRequestDetails reqDetails = new MaxDeviceCountRequestDetails();
        reqDetails.setModuleType(ModuleType.STORE);
        reqDetails.setModuleId(storeId);
        reqDetails.setRequestedDeviceMaxCount(5);

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setMaxDeviceCount(10);
        store.setCurrentDeviceCount(8);

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setMaxDeviceCount(50);
        merchant.setCurrentDeviceCount(20);

        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));
        when(merchantDetailsRepository.save(any())).thenReturn(merchant);
        when(storeDetailsRepository.save(any())).thenReturn(store);
        when(auditDetailsRepository.save(any())).thenReturn(new AuditDetails());

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenAnswer(inv -> {
                Class<?> clz = inv.getArgument(0);
                if (clz == StoreDetails.class) {
                    return store;
                }
                return merchant;
            });
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");

            maxDeviceCountRequestService.updateMaxDeviceCount("ref-123", reqDetails);
            verify(storeDetailsRepository).save(any(StoreDetails.class));
            verify(merchantDetailsRepository).save(any(MerchantDetails.class));
        }
    }

    @Test
    void testUpdateMaxDeviceCountStoreExceedsMerchantLimit() {
        prepareMockJwt();
        UUID storeId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();

        MaxDeviceCountRequestDetails reqDetails = new MaxDeviceCountRequestDetails();
        reqDetails.setModuleType(ModuleType.STORE);
        reqDetails.setModuleId(storeId);
        reqDetails.setRequestedDeviceMaxCount(25);

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setMaxDeviceCount(10);
        store.setCurrentDeviceCount(5);

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setCurrentDeviceCount(5);

        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenAnswer(inv -> {
                Class<?> clz = inv.getArgument(0);
                if (clz == StoreDetails.class) {
                    return store;
                }
                return merchant;
            });

            assertThrows(CommonValidationException.class, () -> maxDeviceCountRequestService.updateMaxDeviceCount("ref-123", reqDetails));
        }
    }

    @Test
    void testUpdateMaxDeviceCountMerchant() {
        prepareMockJwt();
        UUID merchantId = UUID.randomUUID();

        MaxDeviceCountRequestDetails reqDetails = new MaxDeviceCountRequestDetails();
        reqDetails.setModuleType(ModuleType.MERCHANT);
        reqDetails.setModuleId(merchantId);
        reqDetails.setRequestedDeviceMaxCount(100);

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setMaxDeviceCount(50);
        merchant.setCurrentDeviceCount(20);

        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));
        when(merchantDetailsRepository.save(any())).thenReturn(merchant);
        when(auditDetailsRepository.save(any())).thenReturn(new AuditDetails());

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(merchant);
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");

            maxDeviceCountRequestService.updateMaxDeviceCount("ref-123", reqDetails);
            verify(merchantDetailsRepository).save(any(MerchantDetails.class));
        }
    }

    @Test
    void testCheckWhetherDeviceRequestExist_True() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherDeviceRequestExistRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.of(getMaxDeviceCountRequestDetails()));

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request);
        assertNotNull(response);
        assertEquals(Boolean.TRUE, response.getIsMaxDeviceRequestExists());
        assertNotNull(response.getOutputData());
    }

    @Test
    void testCheckWhetherDeviceRequestExist_False() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherDeviceRequestExistRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.empty());

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request);
        assertNotNull(response);
        assertEquals(Boolean.FALSE, response.getIsMaxDeviceRequestExists());
    }

    @Test
    void testCheckWhetherDeviceRequestExist_InvalidMerchant() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherDeviceRequestExistRequest();
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request));
        assertNotNull(exception);
        assertEquals(INVALID_MERCHANT_ID, exception.getCode());
    }

    @Test
    void testCheckWhetherDeviceRequestExist_Store_True() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherStoreDeviceRequestExistRequest();
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.of(getMaxDeviceCountRequestDetails()));

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request);
        assertNotNull(response);
        assertEquals(Boolean.TRUE, response.getIsMaxDeviceRequestExists());
        assertNotNull(response.getOutputData());
        @SuppressWarnings("unchecked")
        Map<String, Object> output = (Map<String, Object>) response.getOutputData();
        assertEquals(Boolean.TRUE, output.get("isMaxDeviceRequestExists"));
        assertNotNull(output.get("storeId"));
        assertNotNull(output.get("merchantId"));
        assertEquals("STORE", output.get("moduleType"));
    }

    @Test
    void testCheckWhetherDeviceRequestExist_Store_False() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherStoreDeviceRequestExistRequest();
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.empty());

        MaxDeviceCountRequestResponse response = maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request);
        assertNotNull(response);
        assertEquals(Boolean.FALSE, response.getIsMaxDeviceRequestExists());
        @SuppressWarnings("unchecked")
        Map<String, Object> output = (Map<String, Object>) response.getOutputData();
        assertEquals(Boolean.FALSE, output.get("isMaxDeviceRequestExists"));
        assertEquals("STORE", output.get("moduleType"));
    }

    @Test
    void testCheckWhetherDeviceRequestExist_Store_InvalidStore() {
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherStoreDeviceRequestExistRequest();
        prepareMockJwt();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request));
        assertNotNull(exception);
        assertEquals(INVALID_STORE_ID, exception.getCode());
    }

    @Test
    void testRemainingFetchFilterAndBulkDeleteEdgeBranches() {
        lenient().when(messages.get(anyString())).thenReturn("msg");

        // 1. fetchAllMaxDeviceCountRequests(Request) non-PaginationRequest & null request + filterIfUserIsMerchant branches
        UUID merchId = UUID.randomUUID();
        MerchantDetails jwtMerch = getMerchantDetails();
        jwtMerch.setId(merchId);
        jwtMerch.setName("test-merchant-name");
        prepareMockJwtForMerchant(merchId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false)).thenReturn(Optional.of(jwtMerch));

        MaxDeviceCountRequestDetails nullModuleType = getMaxDeviceCountRequestDetails();
        nullModuleType.setModuleType(null);
        MaxDeviceCountRequestDetails storeMissing = getMaxDeviceCountRequestDetails();
        storeMissing.setModuleType(ModuleType.STORE);
        storeMissing.setModuleId(UUID.randomUUID());
        MaxDeviceCountRequestDetails storeThrows = getMaxDeviceCountRequestDetails();
        storeThrows.setModuleType(ModuleType.STORE);
        storeThrows.setModuleId(UUID.randomUUID());
        MaxDeviceCountRequestDetails merchMatch = getMaxDeviceCountRequestDetails();
        merchMatch.setModuleType(ModuleType.MERCHANT);
        merchMatch.setModuleId(merchId);

        when(storeDetailsRepository.findByIdAndIsDeleted(storeMissing.getModuleId(), false)).thenReturn(Optional.empty());
        when(storeDetailsRepository.findByIdAndIsDeleted(storeThrows.getModuleId(), false)).thenThrow(new RuntimeException("boom"));
        when(maxDeviceCountRequestRepository.findAllByIsDeletedFalse())
                .thenReturn(List.of(nullModuleType, storeMissing, storeThrows, merchMatch));

        Request plainReq = new Request();
        plainReq.setApiInContext(getApiInContext());
        assertEquals(1, ((List<?>) maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(plainReq).getOutputData()).size());
        assertThrows(Exception.class, () -> maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests((Request) null));

        // checkWhetherDeviceRequestExist both moduleId and merchantId null
        CheckWhetherDeviceRequestExistRequest emptyExistReq = new CheckWhetherDeviceRequestExistRequest();
        emptyExistReq.setApiInContext(getApiInContext());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.checkWhetherDeviceRequestExist(emptyExistReq)).getCode());

        // bulkDeleteDevicesWorker: preFailed, missing device, blocked, deleteDeviceInTxnService error/exception, outer catch
        prepareMockJwtForRoleBasedAccess();
        CommonDeviceListRequest delReq = getCommonDeviceListRequest();
        SerialNumbersInfo dMiss = new SerialNumbersInfo("100001", null);
        SerialNumbersInfo dBlk = new SerialNumbersInfo("100002", null);
        SerialNumbersInfo dTxnErr = new SerialNumbersInfo("100003", null);
        SerialNumbersInfo dTxnEx = new SerialNumbersInfo("100004", null);
        delReq.setSerialNumbersInfo(List.of(dMiss, dBlk, dTxnErr, dTxnEx));

        DeviceDetails devBlk = getDeviceDetails();
        devBlk.setStatus(com.ina.gtms.enums.StatusType.BLOCK);
        DeviceDetails devTxnErr = getDeviceDetails();
        devTxnErr.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);
        DeviceDetails devTxnEx = getDeviceDetails();
        devTxnEx.setStatus(com.ina.gtms.enums.StatusType.ACTIVE);

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false))).thenAnswer(inv -> switch ((String) inv.getArgument(0)) {
            case "100002" -> devBlk;
            case "100003" -> devTxnErr;
            case "100004" -> devTxnEx;
            default -> null;
        });
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(jwtMerch));
        ActualTxnObjectResponse badTxn = new ActualTxnObjectResponse();
        ApiOutContext badCtx = new ApiOutContext();
        badCtx.setCode("500");
        badTxn.setApiOutContext(badCtx);
        when(deviceMngServiceHelper.prepareTxnDevice(anyString(), anyString(), any())).thenReturn(new DeviceTxnRequest());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), eq("deviceDelete")))
                .thenReturn(badTxn)
                .thenThrow(new RuntimeException("txn down"));

        maxDeviceCountRequestService.bulkDeviceDeletion("job-mdel-1", delReq);
        verify(bulkJobService).markFailed(eq("job-mdel-1"), eq(4));
        verify(bulkJobService).markCompleted(eq("job-mdel-1"), any());

        delReq.setSerialNumbersInfo(null);
        maxDeviceCountRequestService.bulkDeviceDeletion("job-mdel-null", delReq);
        verify(bulkJobService).markCompleted(eq("job-mdel-null"), any());

        // maxDeviceCountUpdate STORE errors (INVALID_STORE_ID, INVALID_MERCHANT_ID, REQUESTED_COUNT_NOT_PERMITTED_MERCHANT)
        MaxDeviceCountUpdateRequest storeUpdReq = getMaxDeviceCountUpdateRequest();
        storeUpdReq.setModuleType(ModuleType.STORE);
        UUID stId = UUID.fromString(storeUpdReq.getModuleId());
        when(maxDeviceCountRequestRepository.findByModuleIdAndMaxDeviceCountRequestStatusAndIsDeletedFalse(any(), any()))
                .thenReturn(Optional.empty());
        when(storeDetailsRepository.findByIdAndIsDeleted(stId, false)).thenReturn(Optional.empty());
        assertEquals(INVALID_STORE_ID, assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(storeUpdReq)).getCode());

        StoreDetails st = getStoreDetails();
        st.setId(stId);
        st.setMerchantId(merchId);
        st.setMaxDeviceCount(5);
        st.setCurrentDeviceCount(5);
        when(storeDetailsRepository.findByIdAndIsDeleted(stId, false)).thenReturn(Optional.of(st));
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false)).thenReturn(Optional.empty());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(storeUpdReq)).getCode());

        jwtMerch.setCurrentDeviceCount(1);
        storeUpdReq.setRequestedDeviceMaxCount("50");
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchId, false)).thenReturn(Optional.of(jwtMerch));
        assertEquals(REQUESTED_COUNT_NOT_PERMITTED_MERCHANT, assertThrows(CommonValidationException.class,
                () -> maxDeviceCountRequestService.maxDeviceCountUpdate(storeUpdReq)).getCode());

        // bulkStoreUpdate: dup id + failing update + null list + evaluate no-op
        UpdateStoreMaxDeviceCountRequest bulkStReq = new UpdateStoreMaxDeviceCountRequest();
        bulkStReq.setApiInContext(getApiInContext());
        com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo dup1 = new com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo();
        dup1.setId(stId.toString());
        dup1.setRequestedDeviceMaxCount("10");
        com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo dup2 = new com.ina.gtms.model.maxdevicecountrequest.BulkStoreIdsInfo();
        dup2.setId(stId.toString());
        dup2.setRequestedDeviceMaxCount("10");
        bulkStReq.setBulkStoreIdsInfoList(List.of(dup1, dup2));
        when(storeDetailsRepository.findByIdAndIsDeleted(stId, false)).thenReturn(Optional.empty());
        maxDeviceCountRequestService.bulkStoreUpdate("job-bsu-1", bulkStReq);
        verify(bulkJobService, org.mockito.Mockito.times(2)).markFailed(eq("job-bsu-1"), anyInt());

        bulkStReq.setBulkStoreIdsInfoList(null);
        maxDeviceCountRequestService.bulkStoreUpdate("job-bsu-null", bulkStReq);
        verify(bulkJobService).markCompleted(eq("job-bsu-null"), any());
        maxDeviceCountRequestService.evaluate((MaxDeviceCountUpdateRequest) null);
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
