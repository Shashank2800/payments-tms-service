package com.ina.gtms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ina.common.connector.HttpConnectionManager;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.keyauth.service.UserCreationService;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnAcquirerRequest;
import com.ina.gtms.model.acquirertnx.ActualTxnObjectResponse;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceBlockRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceInfo;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceRequest;
import com.ina.gtms.model.device.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import reactor.core.publisher.Mono;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.ina.gtms.enums.EventType;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getMerchantDetails;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@ExtendWith(MockitoExtension.class)
class DeviceMngServiceTest {

    @Mock
    private UserCreationService userCreationService;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private AcquirerTnxDetailsRepository acquirerTnxDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private ModelDetailsRepository modelDetailsRepository;

    @Mock
    private StoreDetailsRepository storeDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private DeviceMngServiceHelper deviceMngServiceHelper;

    @Mock
    private ScheduledParameterDetailsRepository scheduledParameterDetailsRepository;

    @Mock
    private ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Mock
    private SchedulePackageFilesRepository schedulePackageFilesRepository;

    @Mock
    private ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    @Mock
    private HeartBeatDetailsRepository heartBeatDetailsRepository;

    @Mock
    private AcquirerTnxMngService acquirerTnxMngService;

    @Mock
    private HttpConnectionManager connectionManager;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private InaPayMessages messages;

    @Mock
    private BulkJobService bulkJobService;

    @Mock
    private Executor bulkExecutor;

    @InjectMocks
    private DeviceMngService deviceMngService;

    @Test
    void testAddDuplicateDevice() {
        DeviceRequest deviceRequest = createDeviceRequest();
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(true);
        CommonValidationException duplicateDeviceException = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(deviceRequest));
        assertEquals(DUPLICATE_DEVICE, duplicateDeviceException.getCode(),"TMS-5012");
    }

    @Test
    void testAddDeviceWithInvalidMerchantId() {
        DeviceRequest deviceRequest = createDeviceRequest();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(false);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());

        CommonValidationException duplicateDeviceException = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(deviceRequest));
        assertEquals(INVALID_MERCHANT_ID, duplicateDeviceException.getCode(),"TMS-7009");
    }

    @Test
    void testAddDeviceWithInvalidTerminalId() {
        DeviceRequest deviceRequest = createDeviceRequest();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(false);
        when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted(anyString(),anyBoolean())).thenReturn(Boolean.TRUE);

        CommonValidationException duplicateDeviceException = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(deviceRequest));
        assertEquals(INVALID_TERMINAL_ID, duplicateDeviceException.getCode(),"TMS-7039");
    }

    @Test
    void testAddDeviceSuccess() {

            DeviceRequest deviceRequest = createDeviceRequest();
            MerchantDetails merchantDetails = new MerchantDetails();
            merchantDetails.setMerchantGivenId("1234");
            merchantDetails.setName("Test-merchant-Name");
            merchantDetails.setMaxDeviceCount(10);
            merchantDetails.setCurrentDeviceCount(5);

            DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
            deviceTxnRequest.setMId("1234");
            deviceTxnRequest.setStatus("A");

            ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
            ApiOutContext apiOutContext = new ApiOutContext();
            apiOutContext.setCode("SUCCESS");
            actualTxnObjectResponse.setApiOutContext(apiOutContext);
            prepareMockJwt();
            when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                    .thenReturn(false);
            when(modelDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getModelDetails()));
            when(storeDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
            when(acquirerTnxDetailsRepository.findByIdAndStatus(any(),anyString())).thenReturn(Optional.of(getAcquirerTnxDetails()));

            when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                    .thenReturn(Optional.of(merchantDetails));
            when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                    .thenReturn(deviceTxnRequest);
            lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), anyString(), anyString()))
                .thenReturn(actualTxnObjectResponse);

            DeviceDetails deviceDetails = new DeviceDetails();
            when(deviceDetailsRepository.save(any(DeviceDetails.class))).thenReturn(deviceDetails);

            DeviceResponse response = deviceMngService.addDevice(deviceRequest);

            assertNotNull(response);
            verify(deviceDetailsRepository).save(any(DeviceDetails.class));
    }

    @Test
    void addDeviceThrowsExceptionWhenTxnServiceNotReachable() {

        prepareMockJwt();
        DeviceRequest deviceRequest = createDeviceRequest();
        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");
        merchantDetails.setName("Test-merchant-Name");

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(modelDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(),anyString())).thenReturn(Optional.of(getAcquirerTnxDetails()));

        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(false);
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceCreate")
        )).thenReturn(actualTxnObjectResponse);

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(deviceRequest));
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(),"TMS-7026");
    }

    @Test
    void swapDeviceWithInvalidDevice() {
        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.swapDevice(deviceSwapRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void swapDeviceWithInvalidTerminalId() {
        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getDeviceDetails()));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.swapDevice(deviceSwapRequest));
        assertEquals(INVALID_TERMINAL_ID, exception.getCode(),"TMS-7039");
    }

    @Test
    void swapDeviceWithBlockedDevice() {
        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(deviceDetails));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.swapDevice(deviceSwapRequest));
        assertEquals(DEVICE_BLOCKED, exception.getCode(),"TMS-5062");
    }

    @Test
    void swapDeviceWithInvalidMerchant() {
        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.swapDevice(deviceSwapRequest));
        assertEquals(INVALID_MERCHANT_ID, exception.getCode(),"TMS-7009");
    }

    @Test
    void swapDeviceWithSuccess() {

        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        deviceSwapRequest.setTerminalId("123456789");
        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("SUCCESS");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));
        when(deviceMngServiceHelper.prepareTxnDevice(any(DeviceSwapRequest.class)))
                .thenReturn(deviceTxnRequest);
        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getDeviceDetails()));
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), anyString(), anyString()))
                .thenReturn(actualTxnObjectResponse);

        DeviceDetails deviceDetails = new DeviceDetails();
        when(deviceDetailsRepository.save(any(DeviceDetails.class))).thenReturn(deviceDetails);

        CommonResponse response = deviceMngService.swapDevice(deviceSwapRequest);

        assertNotNull(response);
        verify(deviceDetailsRepository).save(any(DeviceDetails.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void swapDeviceThrowsExceptionWhenTxnServiceNotReachable() {

        DeviceSwapRequest deviceSwapRequest = getDeviceSwapRequest();
        deviceSwapRequest.setTerminalId("13456789");
        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");
        prepareMockJwt();
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(merchantDetails));
        when(deviceMngServiceHelper.prepareTxnDevice(any(DeviceSwapRequest.class)))
                .thenReturn(deviceTxnRequest);
        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(getDeviceDetails()));
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceCreate")
        )).thenReturn(actualTxnObjectResponse);

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.swapDevice(deviceSwapRequest));
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(),"TMS-7026");
    }


    @Test
    void getDeviceWithSuccess() {
        GetDeviceRequest deviceRequest = new GetDeviceRequest();
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(deviceDetails));
        DeviceResponse response = deviceMngService.getDevice(deviceRequest);

        assertNotNull(response);
    }

    @Test
    void getDeviceWithInvalidDevice() {
        GetDeviceRequest request = new GetDeviceRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.getDevice(request));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void deleteDeviceWithInvalidDevice() {
        CommonDeleteRequest deviceRequest = getCommonDeleteRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.deleteDevice(deviceRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void deleteDeviceWithInvalidMerchant() {
        CommonDeleteRequest deviceRequest = getCommonDeleteRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.deleteDevice(deviceRequest));
        assertEquals(INVALID_MERCHANT_ID, exception.getCode(),"TMS-7009");
    }

    @Test
    void deleteDeviceWithSuccess() {
        CommonDeleteRequest deviceRequest = getCommonDeleteRequest();

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("SUCCESS");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(),eq(false)))
                .thenReturn(Optional.of(new ArrayList<ScheduledParameterDetails>()));
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), anyString(), anyString()))
                .thenReturn(actualTxnObjectResponse);

        DeviceDetails deviceDetails = new DeviceDetails();
        when(deviceDetailsRepository.save(any(DeviceDetails.class))).thenReturn(deviceDetails);
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.ofNullable(getStoreDetails()));
        CommonResponse response = deviceMngService.deleteDevice(deviceRequest);

        assertNotNull(response);
        verify(deviceDetailsRepository).save(any(DeviceDetails.class));
        verify(auditDetailsRepository, times(2)).save(any(AuditDetails.class));
    }

    @Test
    void deleteDeviceThrowsExceptionWhenTxnServiceNotReachable() {

        CommonDeleteRequest deviceRequest = getCommonDeleteRequest();
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("D");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceDelete")
        )).thenReturn(actualTxnObjectResponse);

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.deleteDevice(deviceRequest));
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(),"TMS-7026");
    }

    @Test
    void deleteDeviceWhenScheduleParameterIsAssociated() {

        CommonDeleteRequest deviceRequest = getCommonDeleteRequest();
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("D");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(getMerchantDetails()));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(),eq(false)))
                .thenReturn(Optional.of(List.of(new ScheduledParameterDetails())));

        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceDelete")
        )).thenReturn(actualTxnObjectResponse);
        CommonResponse response = deviceMngService.deleteDevice(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void updateDeviceWithInvalidDevice() {
        DeviceUpdateRequest deviceUpdateRequest = getDeviceUpdateRequest();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.empty());
        prepareMockJwtForRoleBasedAccess();
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(deviceUpdateRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void updateDeviceWithInvalidMerchant() {
        prepareMockJwt();
        DeviceUpdateRequest deviceUpdateRequest = getDeviceUpdateRequest();
        deviceUpdateRequest.getDeviceInfo().setTerminalId("12423");
        deviceUpdateRequest.getDeviceInfo().setSerialNumber("test-serial-number");
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(deviceUpdateRequest));
        assertEquals(INVALID_MERCHANT_ID, exception.getCode(),"TMS-7009");
    }

    @Test
    void updateDeviceWithSuccess() {

        DeviceUpdateRequest deviceUpdateRequest = getDeviceUpdateRequest();
        deviceUpdateRequest.getDeviceInfo().setTerminalId("12423");
        deviceUpdateRequest.getDeviceInfo().setSerialNumber("test-serial-number");

        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");
        merchantDetails.setName("Test-merchant-Name");
        merchantDetails.setStatus(StatusType.ACTIVE);

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("SUCCESS");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(merchantDetails));
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), anyString(), anyString()))
                .thenReturn(actualTxnObjectResponse);

        DeviceDetails deviceDetails = new DeviceDetails();
        when(deviceDetailsRepository.save(any(DeviceDetails.class))).thenReturn(deviceDetails);
        when(storeDetailsRepository.save(any())).thenReturn(getStoreDetails());
        CommonResponse response = deviceMngService.updateDevice(deviceUpdateRequest);

        assertNotNull(response);
        verify(deviceDetailsRepository).save(any(DeviceDetails.class));
    }

    @Test
    void updateDeviceThrowsExceptionWhenTxnServiceNotReachable() {

        DeviceUpdateRequest deviceUpdateRequest = getDeviceUpdateRequest();
        deviceUpdateRequest.getDeviceInfo().setTerminalId("12423");
        deviceUpdateRequest.getDeviceInfo().setSerialNumber("test-serial-number");

        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");
        merchantDetails.setStatus(StatusType.ACTIVE);
        merchantDetails.setName("Test-merchant-Name");

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        prepareMockJwt();
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getDeviceDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(merchantDetails));
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);

        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceUpdate")
        )).thenReturn(actualTxnObjectResponse);

        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(deviceUpdateRequest));
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, exception.getCode(),"TMS-7026");
    }

    @Test
    void updateDeviceWhenScheduleParameterIsAssociated() {

        DeviceUpdateRequest deviceUpdateRequest = getDeviceUpdateRequest();
        deviceUpdateRequest.getDeviceInfo().setTerminalId("12423");
        deviceUpdateRequest.getDeviceInfo().setSerialNumber("test-serial-number");

        MerchantDetails merchantDetails = new MerchantDetails();
        merchantDetails.setMerchantGivenId("1234");
        merchantDetails.setName("Test-merchant-Name");
        merchantDetails.setStatus(StatusType.ACTIVE);

        merchantDetails.setMerchantGivenId("1234");
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("ERROR");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getDeviceDetails()));
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(merchantDetails));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(),eq(false)))
                .thenReturn(Optional.of(List.of(new ScheduledParameterDetails())));
        prepareMockJwt();
        CommonResponse commonResponse = deviceMngService.updateDevice(deviceUpdateRequest);
        assertEquals(AppErrorConstants.ERROR_BAD_REQUEST, commonResponse.getApiOutContext().getCode(), "0404");
    }

    @Test
    void getDeviceBySNoWithSuccess() {
        GetDevicePOSRequest deviceRequest = new GetDevicePOSRequest();
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceRequest.setSerialNumber("123456789");
        deviceRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);
        DeviceResponse response = deviceMngService.getDeviceBySNo(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void getDeviceBySNoWithInvalidDevice() {
        GetDevicePOSRequest deviceRequest = new GetDevicePOSRequest();
        deviceRequest.setSerialNumber("123456789");
        deviceRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(null);
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.getDeviceBySNo(deviceRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }

    @Test
    void getDeviceBySNoForPosWithSuccess() {
        GetDevicePOSRequest deviceRequest = new GetDevicePOSRequest();
        deviceRequest.setSerialNumber("123442323");
        deviceRequest.setApiInContext(getApiInContext());
        DeviceDetails deviceDetails = getDeviceDetails();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(deviceDetails);
        when(deviceDetailsRepository.save(any())).thenReturn(deviceDetails);
        DeviceResponse response = deviceMngService.getDeviceBySNoForPos(deviceRequest);
        assertNotNull(response);
        assertEquals(StatusType.ACTIVE.name(),response.getApiOutContext().getNextCommandDetails().name(), response.getApiOutContext().getNextCommandDetails().name());
    }

    @Test
    void getDeviceBySNoForPosWithInvalidDevice() {
        GetDevicePOSRequest deviceRequest = new GetDevicePOSRequest();
        deviceRequest.setSerialNumber("123442323");
        deviceRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(null);
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.getDeviceBySNoForPos(deviceRequest));
        assertEquals(INVALID_DEVICE, exception.getCode(),"TMS-5013");
    }


    @Test
    void getAllDevicesWithSuccess() {
        GetAllDeviceRequest deviceRequest = new GetAllDeviceRequest();
        deviceRequest.setApiInContext(getApiInContext());
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findAllByIsDeletedFalse())
                .thenReturn(List.of(deviceDetails).reversed());
        DeviceResponse response = deviceMngService.getAllDevices(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void getAllDevicesWithEmptyResponse() {
        GetAllDeviceRequest deviceRequest = new GetAllDeviceRequest();
        deviceRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.findAllByIsDeletedFalse())
                .thenReturn(Collections.emptyList());
        DeviceResponse response = deviceMngService.getAllDevices(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void getAllDevicesByMerchantId() {
        GetMerchantAssociatedDevicesRequest deviceRequest = new GetMerchantAssociatedDevicesRequest();
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        DeviceDetails deviceDetails = getDeviceDetails();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(deviceDetailsRepository.findAllByMerchantId(any()))
                .thenReturn(Optional.of(List.of(deviceDetails)));
        DeviceResponse response = deviceMngService.getAllDevicesByMerchantId(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void getAllDevicesByMerchantIdWithEmptyList() {
        GetMerchantAssociatedDevicesRequest deviceRequest = new GetMerchantAssociatedDevicesRequest();
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));
        when(deviceDetailsRepository.findAllByMerchantId(any()))
                .thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class, () -> deviceMngService.getAllDevicesByMerchantId(deviceRequest));
        assertEquals(MERCHANT_ASSOCIATED_DEVICES_NOT_FOUND, exception.getCode(),"TMS-7055");
    }

    @Test
    void getAllDevicesByStoreId() {
        GetStoreAssociatedDevicesRequest deviceRequest = new GetStoreAssociatedDevicesRequest();
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        DeviceDetails deviceDetails = getDeviceDetails();
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(StoreDetails.class)));
        when(deviceDetailsRepository.findAllByStoreId(any()))
                .thenReturn(Optional.of(List.of(deviceDetails)));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(any(), any()))
                .thenReturn(Page.empty());
        DeviceResponse response = deviceMngService.getAllDevicesByStoreId(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void getAllDevicesByStoreIdWithEmptyList() {
        GetStoreAssociatedDevicesRequest deviceRequest = new GetStoreAssociatedDevicesRequest();
        deviceRequest.setApiInContext(getApiInContext());
        deviceRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(StoreDetails.class)));
        when(deviceDetailsRepository.findAllByStoreId(any())).thenReturn(Optional.empty());
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngService.getAllDevicesByStoreId(deviceRequest));
        assertEquals(NO_DEVICES_ARE_ASSOCIATED_WITH_GIVEN_STORE_ID,exception.getCode(),"TMS-7033");
    }

    @Test
    void getAllDeviceModelMerchantStoreAndAcquirerCounts() {
        GetAllCountsAssociatedDeviceRequest deviceRequest = new GetAllCountsAssociatedDeviceRequest();
        deviceRequest.setApiInContext(getApiInContext());
        when(deviceDetailsRepository.countByIsDeletedFalse())
                .thenReturn(1L);
        when(merchantDetailsRepository.countByIsDeletedFalse())
                .thenReturn(1L);
        when(storeDetailsRepository.countByIsDeletedFalse())
                .thenReturn(1L);
        DeviceResponse response = deviceMngService.getAllDeviceModelMerchantStoreAndAcquirerCounts(deviceRequest);
        assertNotNull(response);
    }

    @Test
    void testPrepareDeviceFromBulkDeviceCreate() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("deviceCreate")
        )).thenReturn(new ActualTxnObjectResponse());
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareDeviceFromBulkDeviceCreate", BulkDeviceInfo.class, BulkDeviceRequest.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, new BulkDeviceRequest());
        assertTrue(result);
    }

    @Test
    void testPrepareDeviceFromBulkDeviceCreateWithFailedScenario() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("1234");
        deviceTxnRequest.setStatus("A");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode(BAD_REQUEST.name());
        apiOutContext.setMessage("test");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);

        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        lenient().when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(
                any(DeviceTxnRequest.class),
                isNull(),
                eq("bulk")
        )).thenReturn(actualTxnObjectResponse);
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareDeviceFromBulkDeviceCreate", BulkDeviceInfo.class, BulkDeviceRequest.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, new BulkDeviceRequest());
        assertFalse(result);
    }

    @Test
    void testProcessBulkDeviceCreationCreatesJobSuccessfully() {
        BulkDeviceRequest request = getBulkDeviceRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-device-job-id")
                .total(request.getBulkDeviceInfoList().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = deviceMngService.processBulkDeviceCreation(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    private BulkDeviceRequest createValidBulkDeviceRequest() {
        BulkDeviceRequest req = new BulkDeviceRequest();
        req.setBulkDeviceInfoList(List.of(getBulkDeviceInfo().get(0)));
        req.setApiInContext(getApiInContext());
        return req;
    }

    @Test
    void testBulkDeviceCreationProcessesUniqueDevicesSuccessfully() {
        BulkDeviceRequest request = createValidBulkDeviceRequest();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        when(modelDetailsRepository.findByNameAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(merchantDetailsRepository.findByNameAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByMerchantIdAndNameAndIsDeleted(any(), any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByPpNameAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        actualTxnObjectResponse.setApiOutContext(getApiOutContext());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(actualTxnObjectResponse);
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("124534");
        deviceTxnRequest.setStatus("A");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(deviceTxnRequest);

        when(deviceDetailsRepository.saveAll(anyList())).thenReturn(List.of(getDeviceDetails()));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(storeDetailsRepository.save(any())).thenReturn(getStoreDetails());

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenAnswer(inv -> {
                Class<?> target = inv.getArgument(0);
                if (target == StoreDetails.class) return getStoreDetails();
                return getDeviceDetails();
            });
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(DeviceDetails.class))).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(StoreDetails.class), any(StoreDetails.class))).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));

            String jobId = "test-device-job-id";
            deviceMngService.bulkDeviceCreation(jobId, request);

            verify(bulkJobService).markCompleted(anyString(), any());
        }
    }

    @Test
    void testBulkDeviceCreationWithDuplicateInDb() {
        BulkDeviceRequest request = createValidBulkDeviceRequest();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(true);

        String jobId = "test-dup-job-id";
        deviceMngService.bulkDeviceCreation(jobId, request);
        verify(bulkJobService).markFailed(anyString(), anyInt());
    }

    @Test
    void testBulkDeviceCreationWithBatchError() {
        BulkDeviceRequest request = createValidBulkDeviceRequest();
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        when(modelDetailsRepository.findByNameAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getModelDetails()));
        when(merchantDetailsRepository.findByNameAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(storeDetailsRepository.findByMerchantIdAndNameAndIsDeleted(any(), any(), anyBoolean())).thenReturn(Optional.of(getStoreDetails()));
        when(acquirerTnxDetailsRepository.findByPpNameAndStatus(any(), any())).thenReturn(Optional.of(getAcquirerTnxDetails()));

        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        actualTxnObjectResponse.setApiOutContext(getApiOutContext());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(actualTxnObjectResponse);
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("124534");
        deviceTxnRequest.setStatus("A");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(deviceTxnRequest);

        when(deviceDetailsRepository.saveAll(anyList())).thenThrow(new RuntimeException("DB error"));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(getDeviceDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));

            String jobId = "test-batch-err-job-id";
            deviceMngService.bulkDeviceCreation(jobId, request);
            verify(bulkJobService).markFailed(anyString(), anyInt());
        }
    }


    @Test
    void testPrepareAndProcessMerchant() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        when(merchantDetailsRepository.save(any(MerchantDetails.class)))
                .thenReturn(MerchantDetails.builder().id(UUID.randomUUID()).build());
        when(userCreationService.createUserAndAssignMerchantRoleInKeycloak(any(), any(), any(), any(), anyString())).thenReturn(Mono.just(getUserDataRequestList().getFirst()));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::extractBearerToken).thenReturn("test-token");
            mockedStatic.when(() -> GTMSCommonUtils.prepareUserDataRequestList(anyList())).thenReturn(getUserDataRequestList());
            Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessMerchant", BulkDeviceInfo.class, String.class);
            privateMethod.setAccessible(true);
            boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, "url");
            assertTrue(result);
        }

    }

    @Test
    void testPrepareAndProcessMerchantWithExistingMerchantDetails() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();

        when(merchantDetailsRepository.findByNameAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.of(MerchantDetails.builder().id(UUID.randomUUID()).build()));
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessMerchant", BulkDeviceInfo.class, String.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, "url");
        assertTrue(result);
    }

    @Test
    void testPrepareAndProcessMerchantWithFailedReason() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setFailedReason("test duplicate Device reason");
        boolean prepareAndProcessMerchant = getFailedReasonWithMultipleReason("prepareAndProcessMerchant", deviceInfo);
        assertFalse(prepareAndProcessMerchant);
    }

    private boolean getFailedReasonWithMultipleReason(String callingFrom, BulkDeviceInfo deviceInfo) throws NoSuchMethodException, InvocationTargetException, IllegalAccessException {
        Method privateMethod;
        if (callingFrom.equals("prepareAndProcessModel")) {
            privateMethod = DeviceMngService.class.getDeclaredMethod(callingFrom, BulkDeviceInfo.class);
            privateMethod.setAccessible(true);
            return (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        }
        privateMethod = DeviceMngService.class.getDeclaredMethod(callingFrom, BulkDeviceInfo.class, String.class);
        privateMethod.setAccessible(true);
        return (boolean) privateMethod.invoke(deviceMngService, deviceInfo, "url");
    }

    @Test
    void testPrepareAndProcessModel() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        prepareMockJwt();
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setId(UUID.randomUUID());
        modelDetails.setName("test-modelName");
        when(modelDetailsRepository.findByNameAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.empty());
        when(modelDetailsRepository.save(any(ModelDetails.class)))
                .thenReturn(modelDetails);
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessModel", BulkDeviceInfo.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        assertTrue(result);
    }

    @Test
    void testPrepareAndProcessModelWithExistingModelDetails() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setId(UUID.randomUUID());
        when(modelDetailsRepository.findByNameAndIsDeleted(anyString(), anyBoolean()))
                .thenReturn(Optional.of(modelDetails));
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessModel", BulkDeviceInfo.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        assertTrue(result);
    }

    @Test
    void testPrepareAndProcessModelWithFailedReason() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setFailedReason("test duplicate Device reason");
        boolean prepareAndProcessModel = getFailedReasonWithMultipleReason("prepareAndProcessModel", deviceInfo);
        assertFalse(prepareAndProcessModel);
    }

    @Test
    void testPrepareAndProcessStore() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        prepareMockJwt();
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.ofNullable(getMerchantDetails()));
        when(storeDetailsRepository.save(any(StoreDetails.class)))
                .thenReturn(StoreDetails.builder().maxDeviceCount(10).currentDeviceCount(5).id(UUID.randomUUID()).build());
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessStore", BulkDeviceInfo.class, Map.class);
        privateMethod.setAccessible(true);
        Map<String, Integer> map = new ConcurrentHashMap<>();
        boolean prepareAndProcessStore = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, map);
        assertTrue(prepareAndProcessStore);
    }

    @Test
    void testPrepareAndProcessStoreWithExistingStore() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setModelId(UUID.randomUUID());
        when(storeDetailsRepository.findByMerchantIdAndNameAndIsDeleted(any(), anyString(), anyBoolean()))
                .thenReturn(Optional.of(StoreDetails.builder().id(UUID.randomUUID()).name("store").maxDeviceCount(10).currentDeviceCount(5).build()));
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessStore", BulkDeviceInfo.class, Map.class);
        privateMethod.setAccessible(true);
        Map<String, Integer> map = new ConcurrentHashMap<>();
        boolean prepareAndProcessStore = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, map);
        assertTrue(prepareAndProcessStore);
    }

    @Test
    void testPrepareAndProcessStoreWithFailedReason() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setFailedReason("test duplicate Device reason");
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAndProcessStore", BulkDeviceInfo.class, Map.class);
        privateMethod.setAccessible(true);
        Map<String, Integer> map = new ConcurrentHashMap<>();
        boolean prepareAndProcessStore = (boolean) privateMethod.invoke(deviceMngService, deviceInfo, map);
        assertFalse(prepareAndProcessStore);
    }

    @Test
    void testPrepareAcquirerFromDeviceBulk() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setPpId("12345");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode("201");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();
        when(acquirerTnxDetailsRepository.save(any(AcquirerTnxDetails.class)))
                .thenReturn(new AcquirerTnxDetails());
        doReturn(actualTxnObjectResponse).when(deviceMngServiceHelper).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                eq("bulk")
        );
        ActualTxnAcquirerRequest accRequest = new ActualTxnAcquirerRequest();
        when(deviceMngServiceHelper.prepareAcquirerTxnDeviceBulkUpload(any(BulkDeviceInfo.class)))
                .thenReturn(accRequest);

        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAcquirerFromDeviceBulk", BulkDeviceInfo.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        assertTrue(result);
    }

    @Test
    void testPrepareAcquirerFromDeviceBulkWithFailedScenario() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setPpId("12345");
        ActualTxnObjectResponse actualTxnObjectResponse = new ActualTxnObjectResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setCode(BAD_REQUEST.name());
        apiOutContext.setMessage("test");
        actualTxnObjectResponse.setApiOutContext(apiOutContext);
        prepareMockJwt();
        doReturn(actualTxnObjectResponse).when(deviceMngServiceHelper).callApiToSendAcquirerRequest(
                any(ActualTxnAcquirerRequest.class),
                isNull(),
                eq("bulk")
        );
        ActualTxnAcquirerRequest accRequest = new ActualTxnAcquirerRequest();
        when(deviceMngServiceHelper.prepareAcquirerTxnDeviceBulkUpload(any(BulkDeviceInfo.class)))
                .thenReturn(accRequest);

        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAcquirerFromDeviceBulk", BulkDeviceInfo.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        assertFalse(result);
    }

    @Test
    void testPrepareAndProcessAcquirerWithFailedReason() throws Exception {
        BulkDeviceInfo deviceInfo = getBulkDeviceInfoForSuccessScenario();
        deviceInfo.setFailedReason("test duplicate Device reason");
        Method privateMethod = DeviceMngService.class.getDeclaredMethod("prepareAcquirerFromDeviceBulk",  BulkDeviceInfo.class);
        privateMethod.setAccessible(true);
        boolean result = (boolean) privateMethod.invoke(deviceMngService, deviceInfo);
        assertFalse(result);
    }

    @Test
    void testBlockOrUnBlockBulkDevices() {
        BulkDeviceBlockRequest request = getBulkDeviceBlockRequest();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(),eq(false)))
                .thenReturn(Optional.of(List.of()));
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(),anyBoolean()))
                .thenReturn(Optional.of(List.of()));

        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("12345");
        deviceTxnRequest.setStatus("A");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any()))
                .thenReturn(deviceTxnRequest);
        DeviceResponse response = deviceMngService.blockOrUnBlockBulkDevices(request);
        assertNotNull(response);
        verify(deviceDetailsRepository).saveAll(anyList());
    }

    @Test
    void testProcessBulkBlockOrUnBlockCreatesJobSuccessfully() {
        BulkDeviceBlockRequest request = getBulkDeviceBlockRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-block-unblock-job-id")
                .total(request.getSerialNumbersInfo().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = deviceMngService.processBulkBlockOrUnBlock(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    @Test
    void testBulkBlockOrUnBlockDevicesSuccess() {
        BulkDeviceBlockRequest request = getBulkDeviceBlockRequest();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(any(), eq(false)))
                .thenReturn(Optional.of(List.of()));
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(List.of()));
        DeviceTxnRequest deviceTxnRequest = new DeviceTxnRequest();
        deviceTxnRequest.setMId("12345");
        deviceTxnRequest.setStatus("A");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(deviceTxnRequest);
        when(deviceDetailsRepository.saveAll(anyList())).thenReturn(List.of(getDeviceDetails()));

        deviceMngService.bulkBlockOrUnBlockDevices("test-job-id", request);

        verify(deviceDetailsRepository).saveAll(anyList());
        verify(auditDetailsRepository).saveAll(anyList());
    }

    @Test
    void testBulkBlockOrUnBlockDevicesWithNullDevice() {
        BulkDeviceBlockRequest request = getBulkDeviceBlockRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);

        deviceMngService.bulkBlockOrUnBlockDevices("test-job-id-null", request);

        verify(bulkJobService).markFailed(anyString(), anyInt());
        verify(deviceDetailsRepository, never()).saveAll(anyList());
    }


    @Test
    void testGetFcmAccessTokenAndSave(){
        PushFcmAccessTokenRequest request = getPushFcmAccessTokenRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        DeviceResponse response = deviceMngService.getFcmAccessTokenAndSave(request);
        assertNotNull(response);
        verify(deviceDetailsRepository).save(any());
    }


    @Test
    void testGetFcmAccessTokenAndSaveThrowsInvalidDevice(){
        PushFcmAccessTokenRequest request = getPushFcmAccessTokenRequest();
        CommonValidationException exception = Assertions.assertThrows(CommonValidationException.class,
                () -> deviceMngService.getFcmAccessTokenAndSave(request));
        assertNotNull(exception);
        assertEquals(INVALID_DEVICE,exception.getCode(),"TMS-5013");
    }

    @Test
    void testDeleteBulkDevice(){
        CommonDeviceListRequest request = getCommonDeviceListRequest();
        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-delete-job-id")
                .total(request.getSerialNumbersInfo().size())
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(any(), anyInt())).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());
        BulkJobStatusResponse response = deviceMngService.processBulkDeviceDeletion(request);
        assertNotNull(response);
        verify(bulkJobService).createJob(any(), anyInt());
    }

    private CommonDeviceListRequest createValidCommonDeviceListRequest() {
        CommonDeviceListRequest request = new CommonDeviceListRequest();
        request.setSerialNumbersInfo(List.of(new SerialNumbersInfo("123456", "")));
        request.setApiInContext(getApiInContext());
        request.setEventType(EventType.DEVICE);
        request.setEventSubType(EventSubType.DELETE);
        return request;
    }

    @Test
    void testDeleteBulkDeviceWithNullDevice() {
        CommonDeviceListRequest request = createValidCommonDeviceListRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
        deviceMngService.bulkDeviceDeletion("test-null-job-id", request);
        verify(bulkJobService).markFailed(anyString(), anyInt());
        verify(deviceDetailsRepository, never()).save(any());
    }

    @Test
    void testDeleteBulkDeviceWithBlockedDevice() {
        CommonDeviceListRequest request = createValidCommonDeviceListRequest();
        DeviceDetails blockedDevice = getDeviceDetails();
        blockedDevice.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(blockedDevice);
        deviceMngService.bulkDeviceDeletion("test-blocked-job-id", request);
        verify(bulkJobService).markFailed(anyString(), anyInt());
        verify(deviceDetailsRepository, never()).save(any());
    }

    @Test
    void testDeleteBulkDeviceWithFailedResponse() {
        CommonDeviceListRequest request = createValidCommonDeviceListRequest();
        prepareMockJwtForRoleBasedAccess();
        DeviceDetails deviceDetails = getDeviceDetails();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(deviceDetails));
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));

        ActualTxnObjectResponse dts = new ActualTxnObjectResponse();
        ApiOutContext failContext = new ApiOutContext();
        failContext.setCode("FAILED");
        failContext.setMessage("Txn failed");
        dts.setApiOutContext(failContext);
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(new DeviceTxnRequest());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(dts);

        deviceMngService.bulkDeviceDeletion("test-failed-response-job-id", request);
        // TXN failure causes the device to be in the failed list
        verify(bulkJobService).markFailed(anyString(), anyInt());
    }

    @Test
    void testUpdateDeviceStoreChangedSuccess() {
        UUID modelId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();
        UUID newStoreId = UUID.randomUUID();
        UUID oldStoreId = UUID.randomUUID();

        DeviceUpdateRequest request = getDeviceUpdateRequest();
        DeviceInfo deviceInfo = request.getDeviceInfo();
        deviceInfo.setModelId(modelId.toString());
        deviceInfo.setMerchantId(merchantId.toString());
        deviceInfo.setStoreId(newStoreId.toString());
        deviceInfo.setStoreName("New-Store-Name");
        deviceInfo.setAcquirerIds(List.of());

        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setStoreId(oldStoreId);
        existingDevice.setStoreName("Old-Store-Name");
        existingDevice.setSerialNumber(deviceInfo.getSerialNumber());
        existingDevice.setTerminalId(deviceInfo.getTerminalId());
        existingDevice.setMerchantId(merchantId);

        when(deviceDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false)).thenReturn(Optional.of(existingDevice));

        ModelDetails modelDetails = getModelDetails();
        modelDetails.setName(deviceInfo.getModelName());
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(modelDetails));

        StoreDetails changedStore = getStoreDetails();
        changedStore.setId(newStoreId);
        changedStore.setMerchantId(merchantId);
        changedStore.setName("New-Store-Name");
        changedStore.setCurrentDeviceCount(5);
        when(storeDetailsRepository.findByIdAndIsDeleted(newStoreId, false)).thenReturn(Optional.of(changedStore));

        StoreDetails previousStore = getStoreDetails();
        previousStore.setId(oldStoreId);
        previousStore.setMerchantId(merchantId);
        previousStore.setName("Old-Store-Name");
        previousStore.setCurrentDeviceCount(3);
        when(storeDetailsRepository.findByIdAndIsDeleted(oldStoreId, false)).thenReturn(Optional.of(previousStore));
        when(storeDetailsRepository.save(any())).thenReturn(changedStore);

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setName(deviceInfo.getMerchantName());
        merchant.setStatus(StatusType.ACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        ActualTxnObjectResponse txnResponse = new ActualTxnObjectResponse();
        ApiOutContext outCtx = new ApiOutContext();
        outCtx.setCode(AppErrorConstants.SUCCESS_CODE);
        txnResponse.setApiOutContext(outCtx);
        DeviceTxnRequest txnReq = new DeviceTxnRequest();
        txnReq.setMId("12345");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(txnReq);
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(txnResponse);

        when(deviceDetailsRepository.save(any())).thenReturn(existingDevice);

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenAnswer(inv -> {
                Class<?> clz = inv.getArgument(0);
                if (clz == StoreDetails.class) {
                    return previousStore;
                }
                return existingDevice;
            });
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            mockedStatic.when(() -> GTMSCommonUtils.prepareAuditDetails(any(), any(), any(), any(), anyString())).thenReturn(new AuditDetails());
            mockedStatic.when(GTMSCommonUtils::getUserName).thenReturn("testUser");
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));

            CommonResponse response = deviceMngService.updateDevice(request);
            assertNotNull(response);
        }
    }

    @Test
    void testUpdateDeviceSerialNumberMismatch() {
        DeviceUpdateRequest request = getDeviceUpdateRequest();
        request.getDeviceInfo().setMerchantId(UUID.randomUUID().toString());
        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setSerialNumber("different-serial");
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(existingDevice));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));
            assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(request));
        }
    }

    @Test
    void testUpdateDeviceTerminalIdMismatch() {
        DeviceUpdateRequest request = getDeviceUpdateRequest();
        request.getDeviceInfo().setMerchantId(UUID.randomUUID().toString());
        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setSerialNumber(request.getDeviceInfo().getSerialNumber());
        existingDevice.setTerminalId("different-terminal");
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(existingDevice));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));
            assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(request));
        }
    }

    @Test
    void testUpdateDeviceMerchantNameMismatch() {
        UUID modelId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        DeviceUpdateRequest request = getDeviceUpdateRequest();
        DeviceInfo deviceInfo = request.getDeviceInfo();
        deviceInfo.setModelId(modelId.toString());
        deviceInfo.setMerchantId(merchantId.toString());
        deviceInfo.setStoreId(storeId.toString());
        deviceInfo.setStoreName("Store-Name");
        deviceInfo.setMerchantName("Given-Name");
        deviceInfo.setAcquirerIds(List.of());

        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setSerialNumber(deviceInfo.getSerialNumber());
        existingDevice.setTerminalId(deviceInfo.getTerminalId());
        existingDevice.setMerchantId(merchantId);
        existingDevice.setStoreName("Store-Name");
        existingDevice.setStoreId(storeId);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(existingDevice));

        ModelDetails model = getModelDetails();
        model.setName(deviceInfo.getModelName());
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(model));

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setName("Store-Name");
        store.setCurrentDeviceCount(5);
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setName("Different-Merchant-Name");
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(existingDevice);
            assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(request));
        }
    }

    @Test
    void testUpdateDeviceMerchantInactive() {
        UUID modelId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        DeviceUpdateRequest request = getDeviceUpdateRequest();
        DeviceInfo deviceInfo = request.getDeviceInfo();
        deviceInfo.setModelId(modelId.toString());
        deviceInfo.setMerchantId(merchantId.toString());
        deviceInfo.setStoreId(storeId.toString());
        deviceInfo.setStoreName("Store-Name");
        deviceInfo.setAcquirerIds(List.of());

        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setSerialNumber(deviceInfo.getSerialNumber());
        existingDevice.setTerminalId(deviceInfo.getTerminalId());
        existingDevice.setMerchantId(merchantId);
        existingDevice.setStoreName("Store-Name");
        existingDevice.setStoreId(storeId);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(existingDevice));

        ModelDetails model = getModelDetails();
        model.setName(deviceInfo.getModelName());
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(model));

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setName("Store-Name");
        store.setCurrentDeviceCount(5);
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setName(deviceInfo.getMerchantName());
        merchant.setStatus(StatusType.INACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(existingDevice);
            assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(request));
        }
    }

    @Test
    void testUpdateDeviceTxnServiceNotReachable() {
        UUID modelId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();

        DeviceUpdateRequest request = getDeviceUpdateRequest();
        DeviceInfo deviceInfo = request.getDeviceInfo();
        deviceInfo.setModelId(modelId.toString());
        deviceInfo.setMerchantId(merchantId.toString());
        deviceInfo.setStoreId(storeId.toString());
        deviceInfo.setStoreName("Store-Name");
        deviceInfo.setAcquirerIds(List.of());

        DeviceDetails existingDevice = getDeviceDetails();
        existingDevice.setSerialNumber(deviceInfo.getSerialNumber());
        existingDevice.setTerminalId(deviceInfo.getTerminalId());
        existingDevice.setMerchantId(merchantId);
        existingDevice.setStoreName("Store-Name");
        existingDevice.setStoreId(storeId);
        when(deviceDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(existingDevice));

        ModelDetails model = getModelDetails();
        model.setName(deviceInfo.getModelName());
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(model));

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        store.setName("Store-Name");
        store.setCurrentDeviceCount(5);
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        merchant.setName(deviceInfo.getMerchantName());
        merchant.setStatus(StatusType.ACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        ActualTxnObjectResponse txnResponse = new ActualTxnObjectResponse();
        ApiOutContext outCtx = new ApiOutContext();
        outCtx.setCode(BAD_REQUEST.name());
        txnResponse.setApiOutContext(outCtx);
        DeviceTxnRequest txnReq = new DeviceTxnRequest();
        txnReq.setMId("12345");
        when(deviceMngServiceHelper.prepareTxnDevice(any(), any(), any())).thenReturn(txnReq);
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), any())).thenReturn(txnResponse);

        try (MockedStatic<GTMSCommonUtils> mockedStatic = mockStatic(GTMSCommonUtils.class)) {
            mockedStatic.when(GTMSCommonUtils::getUserRoles).thenReturn(List.of("ROLE_ADMIN"));
            mockedStatic.when(() -> GTMSCommonUtils.copyProperties(any(Class.class), any())).thenReturn(existingDevice);
            mockedStatic.when(() -> GTMSCommonUtils.getChangeSet(any(), any())).thenReturn(new Changeset(Set.of(), Set.of(), Set.of()));
            assertThrows(CommonValidationException.class, () -> deviceMngService.updateDevice(request));
        }
    }

    @Test
    void testAddSwapUpdateAndPosResponseEdgeBranches() {
        lenient().when(messages.get(anyString())).thenReturn("msg");
        prepareMockJwtForRoleBasedAccess();

        // addDevice: serial == terminal, merchant mismatch, merchant name mismatch, store count<=0, dts failure
        DeviceRequest addReq = createDeviceRequest();
        addReq.getDeviceInfo().setTerminalId(addReq.getDeviceInfo().getSerialNumber());
        assertEquals(SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME, assertThrows(CommonValidationException.class,
                () -> deviceMngService.addDevice(addReq)).getCode());

        DeviceRequest addReq2 = createDeviceRequest();
        MerchantDetails jwtMerch = getMerchantDetails();
        jwtMerch.setName("test-merchant-name");
        prepareMockJwtForMerchant(jwtMerch.getId());
        when(merchantDetailsRepository.findByIdAndIsDeleted(jwtMerch.getId(), false)).thenReturn(Optional.of(jwtMerch));
        assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq2));

        prepareMockJwtForRoleBasedAccess();
        MerchantDetails dbMerch = getMerchantDetails();
        dbMerch.setId(UUID.fromString(addReq2.getDeviceInfo().getMerchantId()));
        dbMerch.setName("DIFFERENT_NAME");
        when(merchantDetailsRepository.findByIdAndIsDeleted(dbMerch.getId(), false)).thenReturn(Optional.of(dbMerch));
        assertEquals(INVALID_MERCHANT_NAME, assertThrows(CommonValidationException.class,
                () -> deviceMngService.addDevice(addReq2)).getCode());

        dbMerch.setName(addReq2.getDeviceInfo().getMerchantName());
        ModelDetails model = getModelDetails();
        model.setName(addReq2.getDeviceInfo().getModelName());
        model.setModelLogoUrl("https://logo.png");
        when(modelDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(model));
        StoreDetails zeroStore = getStoreDetails();
        zeroStore.setMerchantId(dbMerch.getId());
        zeroStore.setName(addReq2.getDeviceInfo().getStoreName());
        zeroStore.setCurrentDeviceCount(0);
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), eq(false))).thenReturn(Optional.of(zeroStore));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(any(), eq("A"))).thenReturn(Optional.of(new AcquirerTnxDetails()));
        assertEquals(MAX_DEVICE_COUNT_LIMIT_REACHED, assertThrows(CommonValidationException.class,
                () -> deviceMngService.addDevice(addReq2)).getCode());

        zeroStore.setCurrentDeviceCount(5);
        ActualTxnObjectResponse failDts = new ActualTxnObjectResponse();
        ApiOutContext failCtx = new ApiOutContext();
        failCtx.setCode("500");
        failDts.setApiOutContext(failCtx);
        when(deviceMngServiceHelper.prepareTxnDevice(anyString(), anyString(), any())).thenReturn(new DeviceTxnRequest());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), eq("deviceCreate"))).thenReturn(failDts);
        assertEquals(INA_TXN_SERVICE_IS_NOT_REACHABLE, assertThrows(CommonValidationException.class,
                () -> deviceMngService.addDevice(addReq2)).getCode());

        // swapDevice: serial == terminal, BLOCK, no change, duplicate serial/terminal, all 4 scheduled blocks
        DeviceSwapRequest swapReq = getDeviceSwapRequest();
        UUID devId = swapReq.getGtmsCommonRequest().getId();
        swapReq.setTerminalId(swapReq.getSerialNumber());
        assertEquals(SERIAL_NUMBER_AND_TERMINAL_ID_SHOULD_NOT_SAME, assertThrows(CommonValidationException.class,
                () -> deviceMngService.swapDevice(swapReq)).getCode());

        swapReq.setTerminalId("NEW-TID-1");
        DeviceDetails blockedDev = getDeviceDetails();
        blockedDev.setId(devId);
        blockedDev.setStatus(StatusType.BLOCK);
        when(deviceDetailsRepository.findByIdAndIsDeleted(devId, false)).thenReturn(Optional.of(blockedDev));
        assertEquals(DEVICE_BLOCKED, assertThrows(CommonValidationException.class,
                () -> deviceMngService.swapDevice(swapReq)).getCode());

        blockedDev.setStatus(StatusType.ACTIVE);
        swapReq.setSerialNumber(blockedDev.getSerialNumber());
        swapReq.setTerminalId(blockedDev.getTerminalId());
        assertEquals(NO_CHANGE_IN_SERIAL_NUMBER_OR_TERMINAL_ID, assertThrows(CommonValidationException.class,
                () -> deviceMngService.swapDevice(swapReq)).getCode());

        swapReq.setSerialNumber("999000111");
        swapReq.setTerminalId("TID-999");
        DeviceDetails dupSerialDev = getDeviceDetails();
        dupSerialDev.setId(UUID.randomUUID());
        dupSerialDev.setSerialNumber("999000111");
        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(List.of(dupSerialDev));
        assertEquals(INVALID_SERIAL_NUMBER, assertThrows(CommonValidationException.class,
                () -> deviceMngService.swapDevice(swapReq)).getCode());

        dupSerialDev.setSerialNumber("OTHER-SN");
        dupSerialDev.setTerminalId("TID-999");
        assertEquals(INVALID_TERMINAL_ID, assertThrows(CommonValidationException.class,
                () -> deviceMngService.swapDevice(swapReq)).getCode());

        when(deviceDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Collections.emptyList());
        when(merchantDetailsRepository.findByIdAndIsDeleted(blockedDev.getMerchantId(), false)).thenReturn(Optional.of(dbMerch));
        when(scheduledParameterDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenReturn(Optional.of(List.of(ScheduledParameterDetails.builder().id(UUID.randomUUID()).status(com.ina.gtms.enums.ScheduleStatus.ACTIVE).build())));
        when(scheduleConfigFilesRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenReturn(Optional.of(List.of(ScheduleConfigFiles.builder().id(UUID.randomUUID()).status(com.ina.gtms.enums.ScheduleConfigFilesStatus.ACTIVE).build())));
        when(schedulePackageFilesRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenReturn(Optional.of(List.of(SchedulePackageFiles.builder().id(UUID.randomUUID()).status(com.ina.gtms.enums.SchedulePackageFilesStatus.ACTIVE).build())));
        when(scheduledRkiKeysRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenReturn(Optional.of(List.of(ScheduleRkiKeys.builder().id(UUID.randomUUID()).status(com.ina.gtms.enums.ScheduleStatus.ACTIVE).build())));
        assertNotNull(deviceMngService.swapDevice(swapReq));

        // prepareDeviceResponseForPos INACTIVE / BLOCK + getAllDevices merchant role + getAllCounts merchant role
        DeviceDetails posDev = getDeviceDetails();
        posDev.setStatus(StatusType.INACTIVE);
        assertNotNull(deviceMngService.prepareDeviceResponseForPos(addReq2, posDev, messages));
        posDev.setStatus(StatusType.BLOCK);
        posDev.setDeviceRegisteredOn(null);
        assertNotNull(deviceMngService.prepareDeviceResponseForPos(addReq2, posDev, messages));

        try {
            prepareMockJwtForMerchant(jwtMerch.getId());
            posDev.setIsDeleted(false);
            posDev.setMerchantId(jwtMerch.getId());
            when(deviceDetailsRepository.findAllByMerchantId(jwtMerch.getId())).thenReturn(Optional.of(List.of(posDev)));
            when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(anyString(), any(org.springframework.data.domain.Pageable.class)))
                    .thenReturn(new org.springframework.data.domain.PageImpl<>(Collections.emptyList()));
            GetAllDeviceRequest getAllReq = new GetAllDeviceRequest();
            getAllReq.setApiInContext(getApiInContext());
            assertEquals(1, ((List<?>) deviceMngService.getAllDevices(getAllReq).getOutputData()).size());
        } finally {
            org.springframework.security.core.context.SecurityContextHolder.clearContext();
        }
    }

    @Test
    void testBulkDeviceCreationBlockAndDeletionEdgeBranches() {
        lenient().when(messages.get(anyString())).thenReturn("msg");
        prepareMockJwtForRoleBasedAccess();

        // 1. bulkDeviceCreation: validation dup row/serial==terminal/dup terminal, DB dup & exception, outer catch
        BulkDeviceRequest bulkReq = getBulkDeviceRequest();
        BulkDeviceInfo sameSerTid = getBulkDeviceInfoForSuccessScenario();
        sameSerTid.setRowNo("1");
        sameSerTid.setSerialNumber("111222");
        sameSerTid.setTerminalId("111222");
        BulkDeviceInfo dupRowAndTid = getBulkDeviceInfoForSuccessScenario();
        dupRowAndTid.setRowNo("1");
        dupRowAndTid.setSerialNumber("333444");
        dupRowAndTid.setTerminalId("111222");
        BulkDeviceInfo dbDupSer = getBulkDeviceInfoForSuccessScenario();
        dbDupSer.setRowNo("2");
        dbDupSer.setSerialNumber("555666");
        dbDupSer.setTerminalId("TID555");
        BulkDeviceInfo dbDupTid = getBulkDeviceInfoForSuccessScenario();
        dbDupTid.setRowNo("3");
        dbDupTid.setSerialNumber("777888");
        dbDupTid.setTerminalId("TID777");
        BulkDeviceInfo dbEx = getBulkDeviceInfoForSuccessScenario();
        dbEx.setRowNo("4");
        dbEx.setSerialNumber("999111");
        dbEx.setTerminalId("TID999");

        bulkReq.setBulkDeviceInfoList(List.of(sameSerTid, dupRowAndTid, dbDupSer, dbDupTid, dbEx));
        lenient().when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted("555666", false)).thenReturn(true);
        lenient().when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted("TID777", false)).thenReturn(true);
        lenient().when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted("999111", false)).thenThrow(new RuntimeException("db err"));
        deviceMngService.bulkDeviceCreation("job-dev-1", bulkReq);
        verify(bulkJobService).markFailed(eq("job-dev-1"), anyInt());
        verify(bulkJobService).markCompleted(eq("job-dev-1"), any());

        bulkReq.setBulkDeviceInfoList(null);
        deviceMngService.bulkDeviceCreation("job-dev-null", bulkReq);
        verify(bulkJobService).markCompleted(eq("job-dev-null"), any());

        // 2. bulkBlockOrUnBlockDevices: invalid, inactive merchant, eligible block/unblock, updateInTxnService errors, outer catch
        BulkDeviceBlockRequest blkReq = getBulkDeviceBlockRequest();
        blkReq.setIsBlock("true");
        SerialNumbersInfo s1 = new SerialNumbersInfo("100001", null);
        SerialNumbersInfo s2 = new SerialNumbersInfo("100002", null);
        blkReq.setSerialNumbersInfo(List.of(s1, s2));
        DeviceDetails d2 = getDeviceDetails();
        d2.setSerialNumber("100002");
        MerchantDetails inactM = getMerchantDetails();
        inactM.setId(d2.getMerchantId());
        inactM.setStatus(StatusType.INACTIVE);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(anyString(), eq(false)))
                .thenAnswer(inv -> "100002".equals(inv.getArgument(0)) ? d2 : null);
        when(merchantDetailsRepository.findByIdAndIsDeleted(d2.getMerchantId(), false)).thenReturn(Optional.of(inactM));
        deviceMngService.bulkBlockOrUnBlockDevices("job-blk-1", blkReq);
        verify(bulkJobService).markFailed(eq("job-blk-1"), anyInt());

        blkReq.setSerialNumbersInfo(null);
        deviceMngService.bulkBlockOrUnBlockDevices("job-blk-null", blkReq);
        verify(bulkJobService).markCompleted(eq("job-blk-null"), any());

        // updateInTxnService non-success + CommonValidationException catch
        ActualTxnObjectResponse badTxn = new ActualTxnObjectResponse();
        ApiOutContext badCtx = new ApiOutContext();
        badCtx.setCode("500");
        badTxn.setApiOutContext(badCtx);
        when(deviceMngServiceHelper.prepareTxnDevice(anyString(), anyString(), any())).thenReturn(new DeviceTxnRequest());
        when(deviceMngServiceHelper.callApiToSendDeviceTxnRequest(any(), any(), eq("deviceUpdate")))
                .thenReturn(badTxn)
                .thenThrow(new CommonValidationException("r", "503", "down", new Throwable()));
        deviceMngService.updateInTxnService(d2, StatusType.ACTIVE, "MID1", getApiInContext());
        deviceMngService.updateInTxnService(d2, StatusType.BLOCK, "MID1", getApiInContext());

        // 3. bulkDeviceDeletion: BLOCK device, processing exception, outer catch
        CommonDeviceListRequest delReq = getCommonDeviceListRequest();
        delReq.setSerialNumbersInfo(List.of(new SerialNumbersInfo("100001", null), new SerialNumbersInfo("100002", null)));
        d2.setStatus(StatusType.BLOCK);
        deviceMngService.bulkDeviceDeletion("job-ddel-1", delReq);
        verify(bulkJobService).markFailed(eq("job-ddel-1"), anyInt());

        delReq.setSerialNumbersInfo(null);
        deviceMngService.bulkDeviceDeletion("job-ddel-null", delReq);
        verify(bulkJobService).markCompleted(eq("job-ddel-null"), any());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Test
    void testValidateDeviceInfoAndBulkDeletionSuccessNonSuccessAndExceptionBranches() {
        lenient().when(messages.get(anyString())).thenReturn("msg");
        prepareMockJwtForRoleBasedAccess();

        // 1. validateDeviceInfo 6 error paths via addDevice
        DeviceRequest addReq = createDeviceRequest();
        UUID modelId = UUID.fromString(addReq.getDeviceInfo().getModelId());
        UUID storeId = UUID.fromString(addReq.getDeviceInfo().getStoreId());
        UUID acqId = UUID.fromString(addReq.getDeviceInfo().getAcquirerIds().get(0));
        when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted(anyString(), eq(false))).thenReturn(false);
        when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted(anyString(), eq(false))).thenReturn(false);
        MerchantDetails mOk = getMerchantDetails();
        mOk.setName(addReq.getDeviceInfo().getMerchantName());
        when(merchantDetailsRepository.findByIdAndIsDeleted(UUID.fromString(addReq.getDeviceInfo().getMerchantId()), false))
                .thenReturn(Optional.of(mOk));

        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.empty());
        assertEquals(INVALID_MODEL_ID, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        ModelDetails m = getModelDetails();
        m.setName("OTHER_MODEL");
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(m));
        assertEquals(INVALID_MODEL_NAME, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        m.setName(addReq.getDeviceInfo().getModelName());
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.empty());
        assertEquals(INVALID_STORE_ID, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        StoreDetails s = getStoreDetails();
        s.setName("OTHER_STORE");
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(s));
        assertEquals(INVALID_STORE_NAME, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        s.setName(addReq.getDeviceInfo().getStoreName());
        s.setMerchantId(UUID.randomUUID());
        assertEquals(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        s.setMerchantId(UUID.fromString(addReq.getDeviceInfo().getMerchantId()));
        when(acquirerTnxDetailsRepository.findByIdAndStatus(acqId, "A")).thenReturn(Optional.empty());
        assertEquals(INVALID_ACQUIRER_ID, assertThrows(CommonValidationException.class, () -> deviceMngService.addDevice(addReq)).getCode());

        // 2. bulkDeviceDeletion: success, non-Success response, runtime exception
        DeviceDetails activeOk = getDeviceDetails();
        activeOk.setSerialNumber("300001");
        activeOk.setStatus(StatusType.ACTIVE);
        DeviceDetails activeFailMsg = getDeviceDetails();
        activeFailMsg.setSerialNumber("300002");
        activeFailMsg.setStatus(StatusType.ACTIVE);
        DeviceDetails activeEx = getDeviceDetails();
        activeEx.setSerialNumber("300003");
        activeEx.setStatus(StatusType.ACTIVE);

        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("300001", false)).thenReturn(activeOk);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("300002", false)).thenReturn(activeFailMsg);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted("300003", false)).thenReturn(activeEx);

        CommonResponse okResp = new CommonResponse();
        ApiOutContext okCtx = new ApiOutContext();
        okCtx.setMessage("Success");
        okResp.setApiOutContext(okCtx);
        CommonResponse errResp = new CommonResponse();
        ApiOutContext errCtx = new ApiOutContext();
        errCtx.setMessage("Cannot delete");
        errResp.setApiOutContext(errCtx);

        DeviceMngService spySvc = spy(deviceMngService);
        doReturn(okResp).when(spySvc).deleteDevice(argThat(r -> r != null && r.getGtmsCommonRequest() != null && activeOk.getId().equals(r.getGtmsCommonRequest().getId())));
        doReturn(errResp).when(spySvc).deleteDevice(argThat(r -> r != null && r.getGtmsCommonRequest() != null && activeFailMsg.getId().equals(r.getGtmsCommonRequest().getId())));
        doThrow(new RuntimeException("unexpected")).when(spySvc).deleteDevice(argThat(r -> r != null && r.getGtmsCommonRequest() != null && activeEx.getId().equals(r.getGtmsCommonRequest().getId())));

        CommonDeviceListRequest delReq = getCommonDeviceListRequest();
        delReq.setSerialNumbersInfo(List.of(
                new SerialNumbersInfo("300001", null),
                new SerialNumbersInfo("300002", null),
                new SerialNumbersInfo("300003", null)
        ));
        spySvc.bulkDeviceDeletion("job-ddel-mix", delReq);
        verify(bulkJobService).markSuccess("job-ddel-mix", 1);
        verify(bulkJobService).markFailed("job-ddel-mix", 2);

        // 3. setDeviceIsOnline with non-empty HeartBeat + deleteDevice BLOCK & INACTIVE merchant + bulkDeviceCreation terminal dup / model fail
        when(deviceDetailsRepository.findByIdAndIsDeleted(activeOk.getId(), false)).thenReturn(Optional.of(activeOk));
        StoreDetails hbSt = getStoreDetails();
        hbSt.setHeartBeatTimeInterval(30);
        when(storeDetailsRepository.findByIdAndIsDeleted(activeOk.getStoreId(), false)).thenReturn(Optional.of(hbSt));
        com.ina.gtms.entity.HeartBeatDetails hbRec = new com.ina.gtms.entity.HeartBeatDetails();
        hbRec.setCreatedTs(java.sql.Timestamp.from(java.time.Instant.now()));
        when(heartBeatDetailsRepository.findRecentHeartBeatBySerialNumber(eq("300001"), any(org.springframework.data.domain.Pageable.class)))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(hbRec)));
        GetDeviceRequest getByIdReq = new GetDeviceRequest();
        getByIdReq.setApiInContext(getApiInContext());
        com.ina.common.model.GTMSCommonRequest gcr = new com.ina.common.model.GTMSCommonRequest();
        gcr.setId(activeOk.getId());
        getByIdReq.setGtmsCommonRequest(gcr);
        assertNotNull(deviceMngService.getDevice(getByIdReq));

        CommonDeleteRequest cDel = new CommonDeleteRequest();
        cDel.setApiInContext(getApiInContext());
        cDel.setGtmsCommonRequest(gcr);
        activeOk.setStatus(StatusType.BLOCK);
        assertEquals(DEVICE_BLOCKED, assertThrows(CommonValidationException.class, () -> deviceMngService.deleteDevice(cDel)).getCode());

        activeOk.setStatus(StatusType.ACTIVE);
        MerchantDetails inactM = getMerchantDetails();
        inactM.setStatus(StatusType.INACTIVE);
        when(merchantDetailsRepository.findByIdAndIsDeleted(activeOk.getMerchantId(), false)).thenReturn(Optional.of(inactM));
        assertEquals(MERCHANT_IS_INACTIVE, assertThrows(CommonValidationException.class, () -> deviceMngService.deleteDevice(cDel)).getCode());

        // bulkDeviceCreation: existing terminalId & model missing in prepareAndProcessModel
        BulkDeviceRequest bdReq = getBulkDeviceRequest();
        BulkDeviceInfo dupTidDb = getBulkDeviceInfoForSuccessScenario();
        dupTidDb.setRowNo("10");
        dupTidDb.setSerialNumber("999001");
        dupTidDb.setTerminalId("88880001");
        BulkDeviceInfo modelMiss = getBulkDeviceInfoForSuccessScenario();
        modelMiss.setRowNo("11");
        modelMiss.setSerialNumber("999002");
        modelMiss.setTerminalId("88880002");
        modelMiss.setModelName("NoSuchModel");
        bdReq.setBulkDeviceInfoList(List.of(dupTidDb, modelMiss));
        lenient().when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted("999001", false)).thenReturn(false);
        lenient().when(deviceDetailsRepository.existsBySerialNumberAndIsDeleted("999002", false)).thenReturn(false);
        lenient().when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted("88880001", false)).thenReturn(true);
        lenient().when(deviceDetailsRepository.existsByTerminalIdAndIsDeleted("88880002", false)).thenReturn(false);
        lenient().when(modelDetailsRepository.findByNameAndIsDeleted("NoSuchModel", false)).thenReturn(Optional.empty());
        deviceMngService.bulkDeviceCreation("job-dev-modfail", bdReq);
        verify(bulkJobService, atLeastOnce()).markFailed(eq("job-dev-modfail"), anyInt());
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
