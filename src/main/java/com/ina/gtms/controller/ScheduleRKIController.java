package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.schedule.GetBySerialNumberRequest;
import com.ina.gtms.model.schedulerki.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ScheduleRkiMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.SCHEDULE_RKI_DELETE;
import static com.ina.gtms.constants.ApiConstants.API_ROOT_GTMS_SCHEDULE_RKI;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_RKI_CREATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_RKI_SELECT;
import static com.ina.gtms.constants.ApiConstants.GET_BY_SERIAL_NUMBER;
import static com.ina.gtms.constants.ApiConstants.GET_MERCHANT_ASSOCIATED_SCHEDULE_RKI;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_SCHEDULE_RKI;
import static com.ina.gtms.constants.ApiConstants.GET_STORE_ASSOCIATED_SCHEDULE_RKI;
import static com.ina.gtms.constants.ApiConstants.UPDATE_SCHEDULE_RKI_ACKNOWLEDGEMENT;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_RKI_UPDATE;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_RKI_KEYS_ACTION_STATUS;
import static com.ina.gtms.constants.ApiConstants.GET_MAX_RKI_COUNT_LIMIT;

@RestController
@RequestMapping(API_ROOT_GTMS_SCHEDULE_RKI)
public class ScheduleRKIController {

    private final ScheduleRkiMngService scheduleRkiMngService;

    @Autowired
    public ScheduleRKIController(ScheduleRkiMngService scheduleRkiMngService) {
        this.scheduleRkiMngService = scheduleRkiMngService;
    }

    @PostMapping(SCHEDULE_RKI_CREATE)
    @Permission("MERCHANT:CREATE")
    public ScheduleRkiResponse createScheduleRki(@RequestBody @Valid CreateScheduledRkiRequest request) {
        return scheduleRkiMngService.createScheduleRkiInfo(request);
    }

    @PostMapping(SCHEDULE_RKI_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public ScheduleRkiResponse updateScheduleRkiInfo(@RequestBody @Valid UpdateScheduledRkiRequest request) {
        return scheduleRkiMngService.updateScheduleRkiInfo(request);
    }

    @PostMapping(SCHEDULE_RKI_DELETE)
    @Permission("MERCHANT:DELETE")
    public ScheduleRkiResponse deleteScheduleRki(@RequestBody @Valid DeleteScheduledRkiRequest request) {
        return scheduleRkiMngService.deleteScheduleRki(request);
    }

    @PostMapping(SCHEDULE_RKI_SELECT)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse selectScheduleRki(@RequestBody @Valid GetScheduledRKIRequest request) {
        return scheduleRkiMngService.selectScheduleRki(request);
    }

    @PostMapping(GET_BY_SERIAL_NUMBER)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse fetchBySerialNumber(@RequestBody @Valid GetBySerialNumberRequest request) {
        return scheduleRkiMngService.fetchBySerialNumber(request);
    }

    @PostMapping(GET_MERCHANT_ASSOCIATED_SCHEDULE_RKI)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse getAllMerchantRelatedRki(
            @RequestBody @Valid GetMerchantAssociatedScheduledRKIRequest request) {
        return scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request);
    }

    @PostMapping(GET_ALL_SCHEDULE_RKI)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse getAllScheduleRki(@RequestBody @Valid PaginationRequest request) {
        return scheduleRkiMngService.getAllScheduleRki(request);
    }

    @PostMapping(GET_STORE_ASSOCIATED_SCHEDULE_RKI)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse getAllStoreRelatedRKi(
            @RequestBody @Valid GetStoreAssociatedScheduledRKIRequest request) {
        return scheduleRkiMngService.getAllStoreRelatedRkiKeys(request);
    }

    // POS Device API: update RKI acknowledgement (skipped per specification)
    @PostMapping(UPDATE_SCHEDULE_RKI_ACKNOWLEDGEMENT)
    public ScheduleRkiResponse updateScheduleRkiAcknowledgement(@RequestBody @Valid RkiScheduleAckRequest request) {
        return scheduleRkiMngService.updateScheduleRkiAcknowledgement(request);
    }

    // POS Device API: get max RKI count limit (skipped per specification)
    @PostMapping(GET_MAX_RKI_COUNT_LIMIT)
    public ScheduleRkiResponse getMaxRkiCountLimit(@RequestBody @Valid GetBySerialNumberRequest request) {
        return scheduleRkiMngService.getMaxRkiCountLimit(request);
    }

    @PostMapping(GET_ALL_RKI_KEYS_ACTION_STATUS)
    @Permission("MERCHANT:READ")
    public ScheduleRkiResponse fetchAllRkiKeysActionStatus(@RequestBody @Valid PaginationRequest request) {
        return scheduleRkiMngService.fetchAllRkiKeysActionStatus(request);
    }

}
