package com.ina.gtms.controller;

import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.service.SetupAuthDeviceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getPosLoginResponse;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getSetupAuthDeviceRequest;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SetupAuthDeviceControllerTest {

    @Mock
    private SetupAuthDeviceService setupAuthDeviceService;

    @InjectMocks
    private SetupAuthDeviceController setupAuthDeviceController;

    @Test
    void testSetupDevice(){
        when(setupAuthDeviceService.authDevice(any())).thenReturn(getPosLoginResponse());
        PosLoginResponse posLoginResponse = setupAuthDeviceController.setupDevice(getSetupAuthDeviceRequest());
        assertNotNull(posLoginResponse);
    }

}
