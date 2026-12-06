package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.SetupAuthDeviceRequest;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetupAuthDeviceServiceTest {

    @Mock
    private DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    private DeviceMngServiceHelper deviceMngServiceHelper;

    @Mock
    private InaPayMessages messages;

    @Mock
    private StoreDetailsRepository storeDetailsRepository;

    @Mock
    private JwtDecoder jwtDecoder;

    @InjectMocks
    private SetupAuthDeviceService setupAuthDeviceService;

    @Test
    void testAuthDevice() {
        ReflectionTestUtils.setField(setupAuthDeviceService, "posLoginUrl", "url");
        SetupAuthDeviceRequest setupAuthDeviceRequest = getSetupAuthDeviceRequest();
        Jwt jwt = mock(Jwt.class);
        when(deviceMngServiceHelper.callApiToFetchToken(any(), anyString())).thenReturn(getPosLoginResponse());
        when(jwtDecoder.decode(anyString())).thenReturn(jwt);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean()))
                .thenReturn(getDeviceDetails());
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.ofNullable(getStoreDetails()));
        PosLoginResponse posLoginResponse = setupAuthDeviceService.authDevice(setupAuthDeviceRequest);
        assertNotNull(posLoginResponse);
    }

    @Test
    void testAuthDeviceThrowsInvalidDevice() {
        ReflectionTestUtils.setField(setupAuthDeviceService, "posLoginUrl", "url");
        SetupAuthDeviceRequest setupAuthDeviceRequest = getSetupAuthDeviceRequest();
        Jwt jwt = mock(Jwt.class);
        when(deviceMngServiceHelper.callApiToFetchToken(any(), anyString())).thenReturn(getPosLoginResponse());
        when(jwtDecoder.decode(anyString())).thenReturn(jwt);
        when(deviceDetailsRepository.findBySerialNumberAndIsDeleted(any(), anyBoolean())).thenReturn(null);
        CommonValidationException exception = Assertions.assertThrows(
                CommonValidationException.class,
                () -> setupAuthDeviceService.authDevice(setupAuthDeviceRequest));
        assertNotNull(exception);
        assertEquals(INVALID_DEVICE, exception.getCode());
    }

}
