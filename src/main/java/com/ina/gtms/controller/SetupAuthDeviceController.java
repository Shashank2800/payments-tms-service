package com.ina.gtms.controller;

import com.ina.gtms.model.authdevice.PosLoginResponse;
import com.ina.gtms.model.authdevice.SetupAuthDeviceRequest;
import com.ina.gtms.service.SetupAuthDeviceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_DEVICE_AUTH;
import static com.ina.gtms.constants.ApiConstants.SETUP_DEVICE_AUTH;

@RestController
@RequestMapping(API_DEVICE_AUTH)
public class SetupAuthDeviceController {

    private final SetupAuthDeviceService setupAuthDeviceService;

    @Autowired
    public SetupAuthDeviceController(SetupAuthDeviceService setupAuthDeviceService) {
        this.setupAuthDeviceService = setupAuthDeviceService;
    }

    @PostMapping(SETUP_DEVICE_AUTH)
    public PosLoginResponse setupDevice(@RequestBody SetupAuthDeviceRequest deviceRequest) {
        return setupAuthDeviceService.authDevice(deviceRequest);
    }

}
