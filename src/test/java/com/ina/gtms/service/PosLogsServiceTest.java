package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.PosLogs;
import com.ina.gtms.model.poslogs.PosLogsCreateRequest;
import com.ina.gtms.model.poslogs.PosLogsGetBySerialNumberRequest;
import com.ina.gtms.model.poslogs.PosLogsResponse;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.PosLogsRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PosLogsServiceTest {

    @Mock
    private PosLogsRepository posLogsRepository;

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    private AuditDetailsRepository auditDetailsRepository;

    @Mock
    private InaPayMessages messages;

    @InjectMocks
    private PosLogsService posLogsService;

    @Test
    void testAddPosLogsSuccess(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        prepareMockJwt();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(getMerchantDetails()));
        when(posLogsRepository.save(any())).thenReturn(getPosLogs());
        posLogsService.evaluate(request);
        PosLogsResponse response = posLogsService.addPosLogs(request);
        assertNotNull(response);
        verify(posLogsRepository).save(any(PosLogs.class));
        verify(auditDetailsRepository).save(any(AuditDetails.class));
    }

    @Test
    void testAddPosLogsWithInvalidSerialNumber(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.addPosLogs(request));
        assertNotNull(exception);
        assertEquals(INVALID_DEVICE, exception.getCode());
    }

    @Test
    void testAddPosLogsWithInvalidTid(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        request.setTid("1234567");
        DeviceDetails deviceDetails = getDeviceDetails();
        deviceDetails.setTerminalId("9876543");
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(deviceDetails);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.addPosLogs(request));
        assertNotNull(exception);
        assertEquals(TERMINAL_ID_NOT_MATCH, exception.getCode());
    }

    @Test
    void testAddPosLogsWithInvalidMidDueToMerchantNotFound(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.addPosLogs(request));
        assertNotNull(exception);
        assertEquals(MID_NOT_MATCH, exception.getCode());
    }

    @Test
    void testAddPosLogsWithInvalidMid(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setMerchantGivenId("123456");
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(merchantDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(merchantDetails));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.addPosLogs(request));
        assertNotNull(exception);
        assertEquals(MID_NOT_MATCH, exception.getCode());
    }

    @Test
    void testFetchPosLogsBySerialNumber(){
        PosLogsGetBySerialNumberRequest request = getPosLogsGetBySerialNumberRequest();
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(posLogsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(List.of(getPosLogs())));
        PosLogsResponse response = posLogsService.fetchPosLogsBySerialNumber(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPosLogsBySerialNumberThrowsInvalidDevice(){
        PosLogsGetBySerialNumberRequest request = getPosLogsGetBySerialNumberRequest();
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.fetchPosLogsBySerialNumber(request));
        assertNotNull(exception);
        assertEquals(INVALID_DEVICE, exception.getCode());
    }

    @Test
    void testFetchPosLogsBySerialNumberThrowsNotFound(){
        PosLogsGetBySerialNumberRequest request = getPosLogsGetBySerialNumberRequest();
        prepareMockJwtForRoleBasedAccess();
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(getDeviceDetails());
        when(posLogsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(List.of()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> posLogsService.fetchPosLogsBySerialNumber(request));
        assertNotNull(exception);
        assertEquals(POS_LOGS_NOT_FOUND, exception.getCode());
    }

}
