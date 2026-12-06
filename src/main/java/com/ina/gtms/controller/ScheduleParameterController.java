package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedule.ScheduledParameterResponse;
import com.ina.gtms.model.schedule.ScheduledParameterRequest;
import com.ina.gtms.model.schedule.CreateScheduledParameterRequest;
import com.ina.gtms.model.schedule.DeleteScheduledParameterRequest;
import com.ina.gtms.model.schedule.GetMerchantAssociatedScheduledParameterRequest;
import com.ina.gtms.model.schedule.GetScheduledParameterRequest;
import com.ina.gtms.model.schedule.GetBySerialNumberRequest;
import com.ina.gtms.model.schedule.GetStoreAssociatedScheduledParameterRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ScheduledParameterMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_GTMS_SCHEDULE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PARAMETER_CREATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PARAMETER_UPDATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PARAMETER_SELECT;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PARAMETER_DELETE;
import static com.ina.gtms.constants.ApiConstants.GET_MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_SCHEDULE_PARAMETERS;
import static com.ina.gtms.constants.ApiConstants.GET_TERMINAL_PARAMETERS;
import static com.ina.gtms.constants.ApiConstants.UPDATE_ACKNOWLEDGEMENT;
import static com.ina.gtms.constants.ApiConstants.GET_STORE_ASSOCIATED_SCHEDULE_PARAMETER;
import static com.ina.gtms.constants.ApiConstants.GET_BY_SERIAL_NUMBER;

@RestController
@RequestMapping(API_ROOT_GTMS_SCHEDULE_PARAMETER)
public class ScheduleParameterController {

    private final ScheduledParameterMngService scheduledParameterMngService;

    @Autowired
    public ScheduleParameterController(ScheduledParameterMngService scheduledParameterMngService) {
        this.scheduledParameterMngService = scheduledParameterMngService;
    }

    @PostMapping(SCHEDULE_PARAMETER_CREATE)
    @Permission("MERCHANT:CREATE")
    public ScheduledParameterResponse createScheduleParameter(@RequestBody @Valid CreateScheduledParameterRequest request) {
        return scheduledParameterMngService.createScheduleParameter(request);
    }

    @PostMapping(SCHEDULE_PARAMETER_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public ScheduledParameterResponse updateScheduleParameter(@RequestBody @Valid ScheduledParameterRequest request) {
        return scheduledParameterMngService.updateScheduleParameter(request);
    }

    @PostMapping(SCHEDULE_PARAMETER_DELETE)
    @Permission("MERCHANT:DELETE")
    public ScheduledParameterResponse deleteScheduleParameter(@RequestBody @Valid DeleteScheduledParameterRequest request) {
        return scheduledParameterMngService.deleteScheduleParameter(request);
    }

    @PostMapping(SCHEDULE_PARAMETER_SELECT)
    @Permission("MERCHANT:READ")
    public ScheduledParameterResponse selectScheduleParameter(@RequestBody @Valid GetScheduledParameterRequest request) {
        return scheduledParameterMngService.selectScheduleParameter(request);
    }

    @PostMapping(GET_MERCHANT_ASSOCIATED_SCHEDULE_PARAMETER)
    @Permission("MERCHANT:READ")
    public ScheduledParameterResponse getAllMerchantRelatedParameters(@RequestBody @Valid GetMerchantAssociatedScheduledParameterRequest request) {
        return scheduledParameterMngService.getAllMerchantRelatedParameters(request);
    }

    @PostMapping(GET_ALL_SCHEDULE_PARAMETERS)
    @Permission("MERCHANT:READ")
    public ScheduledParameterResponse getAllScheduleParameters(@RequestBody @Valid PaginationRequest request) {
        return scheduledParameterMngService.getAllScheduleParameters(request);
    }

    // POS Device API: get terminal parameters (skipped per specification)
    @PostMapping(GET_TERMINAL_PARAMETERS)
    public ScheduledParameterResponse getTerminalParameters(@RequestBody @Valid GetBySerialNumberRequest request) {
        return scheduledParameterMngService.getTerminalParameters(request);
    }

    // POS Device API: update parameter acknowledgement (skipped per specification)
    @PostMapping(UPDATE_ACKNOWLEDGEMENT)
    public ScheduledParameterResponse updateAcknowledge(@RequestBody @Valid CommonScheduleAckRequest request) {
        return scheduledParameterMngService.updateAcknowledge(request);
    }

    @PostMapping(GET_STORE_ASSOCIATED_SCHEDULE_PARAMETER)
    @Permission("MERCHANT:READ")
    public ScheduledParameterResponse getAllStoreRelatedParameters(@RequestBody @Valid GetStoreAssociatedScheduledParameterRequest request) {
        return scheduledParameterMngService.getAllStoreRelatedParameters(request);
    }

    @PostMapping(GET_BY_SERIAL_NUMBER)
    @Permission("MERCHANT:READ")
    public ScheduledParameterResponse fetchBySerialNumber(@RequestBody @Valid GetBySerialNumberRequest request) {
        return scheduledParameterMngService.fetchBySerialNumber(request);
    }

}
