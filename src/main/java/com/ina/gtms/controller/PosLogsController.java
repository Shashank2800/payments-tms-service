package com.ina.gtms.controller;

import com.ina.gtms.model.poslogs.PosLogsCreateRequest;
import com.ina.gtms.model.poslogs.PosLogsGetBySerialNumberRequest;
import com.ina.gtms.model.poslogs.PosLogsResponse;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.PosLogsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.*;

@RestController
@RequestMapping(value = {API_ROOT_TMS_POS_LOGS+"/"})
public class PosLogsController {

    private final PosLogsService posLogsService;

    @Autowired
    public PosLogsController(PosLogsService posLogsService) {
        this.posLogsService = posLogsService;
    }

    @PostMapping(POS_LOGS_CREATE)
    public PosLogsResponse addPosLogs(@RequestBody @Valid PosLogsCreateRequest request){
        return posLogsService.addPosLogs(request);
    }

    @PostMapping(POS_LOGS_GET_BY_SERIAL_NUMBER)
    @Permission("DEVICE:READ")
    public PosLogsResponse fetchPosLogsBySerialNumber(@RequestBody @Valid PosLogsGetBySerialNumberRequest request){
        return posLogsService.fetchPosLogsBySerialNumber(request);
    }

}
