package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduledeviceactions.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ScheduleDeviceActionsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_DELETE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_GET_BY_STORE_ID;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_UPDATE;
import static com.ina.gtms.constants.ApiConstants.UPDATE_DEVICE_ACTIONS_ACKNOWLEDGEMENT;
import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_SCHEDULE_DEVICE_ACTIONS;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_CREATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_DEVICE_ACTIONS_GET_BY_ID;

@RestController
@RequestMapping(API_ROOT_TMS_SCHEDULE_DEVICE_ACTIONS + "/")
public class ScheduleDeviceActionsController {

    private final ScheduleDeviceActionsService scheduleDeviceActionsService;

    @Autowired
    public ScheduleDeviceActionsController(ScheduleDeviceActionsService scheduleDeviceActionsService) {
        this.scheduleDeviceActionsService = scheduleDeviceActionsService;
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_CREATE)
    @Permission("MERCHANT:CREATE")
    public ScheduleDeviceActionsResponse addScheduleDeviceActions(@RequestBody @Valid ScheduleDeviceActionsCreateRequest request){
        return scheduleDeviceActionsService.addScheduleDeviceActions(request);
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_GET_BY_ID)
    @Permission("MERCHANT:READ")
    public ScheduleDeviceActionsResponse fetchScheduleDeviceActionsById(@RequestBody @Valid ScheduleDeviceActionsGetRequest request){
        return scheduleDeviceActionsService.fetchScheduleDeviceActionsById(request);
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public ScheduleDeviceActionsResponse updateScheduleDeviceActions(@RequestBody @Valid ScheduleDeviceActionsUpdateRequest request){
        return scheduleDeviceActionsService.updateScheduleDeviceActions(request);
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_DELETE)
    @Permission("MERCHANT:DELETE")
    public ScheduleDeviceActionsResponse deleteScheduleDeviceActions(@RequestBody @Valid ScheduleDeviceActionsDeleteRequest request){
        return scheduleDeviceActionsService.deleteScheduleDeviceActions(request);
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_GET_ALL)
    @Permission("MERCHANT:READ")
    public ScheduleDeviceActionsResponse fetchAllScheduleDeviceActions(@RequestBody @Valid PaginationRequest request){
        return scheduleDeviceActionsService.fetchAllScheduleDeviceActions(request);
    }

    @PostMapping(SCHEDULE_DEVICE_ACTIONS_GET_BY_STORE_ID)
    @Permission("MERCHANT:READ")
    public ScheduleDeviceActionsResponse fetchScheduleDeviceActionsByStoreId(@RequestBody @Valid ScheduleDeviceActionsGetRequest request){
        return scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request);
    }

    // POS Device API: update device action acknowledgement (skipped per specification)
    @PostMapping(UPDATE_DEVICE_ACTIONS_ACKNOWLEDGEMENT)
    public ScheduleDeviceActionsResponse updateScheduleDeviceActionsAcknowledgement(@RequestBody @Valid CommonScheduleAckRequest request){
        return scheduleDeviceActionsService.updateScheduleDeviceActionsAcknowledgement(request);
    }

}