package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedulepackagefiles.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.SchedulePackageFilesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_SCHEDULE_PACKAGE_FILES;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_CREATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_GET_BY_ID;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_GET_BY_STORE_ID;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_UPDATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_PACKAGE_FILES_DELETE;
import static com.ina.gtms.constants.ApiConstants.GET_TERMINAL_PACKAGE_FILES;
import static com.ina.gtms.constants.ApiConstants.UPDATE_PACKAGE_FILES_ACKNOWLEDGEMENT;

@RestController
@RequestMapping(API_ROOT_TMS_SCHEDULE_PACKAGE_FILES + "/")
public class SchedulePackageFilesController {

    private final SchedulePackageFilesService schedulePackageFilesService;

    @Autowired
    public SchedulePackageFilesController(SchedulePackageFilesService schedulePackageFilesService) {
        this.schedulePackageFilesService = schedulePackageFilesService;
    }

    @PostMapping(value = SCHEDULE_PACKAGE_FILES_CREATE)
    @Permission("MERCHANT:CREATE")
    public SchedulePackageFilesResponse addSchedulePackageFiles(@RequestBody @Valid SchedulePackageFilesCreateRequest request) {
        return schedulePackageFilesService.addSchedulePackageFiles(request);
    }

    @PostMapping(SCHEDULE_PACKAGE_FILES_GET_BY_ID)
    @Permission("MERCHANT:READ")
    public SchedulePackageFilesResponse fetchSchedulePackageFilesById(@RequestBody @Valid SchedulePackageFilesGetRequest request){
        return schedulePackageFilesService.fetchSchedulePackageFilesById(request);
    }

    @PostMapping(value = SCHEDULE_PACKAGE_FILES_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public SchedulePackageFilesResponse updateSchedulePackageFiles(@RequestBody @Valid SchedulePackageFilesUpdateRequest request) {
        return schedulePackageFilesService.updateSchedulePackageFiles(request);
    }

    @PostMapping(SCHEDULE_PACKAGE_FILES_DELETE)
    @Permission("MERCHANT:DELETE")
    public SchedulePackageFilesResponse deleteSchedulePackageFiles(@RequestBody @Valid SchedulePackageFilesDeleteRequest request){
        return schedulePackageFilesService.deleteSchedulePackageFiles(request);
    }

    @PostMapping(SCHEDULE_PACKAGE_FILES_GET_ALL)
    @Permission("MERCHANT:READ")
    public SchedulePackageFilesResponse fetchAllSchedulePackageFiles(@RequestBody @Valid PaginationRequest request){
        return schedulePackageFilesService.fetchAllSchedulePackageFiles(request);
    }

    @PostMapping(SCHEDULE_PACKAGE_FILES_GET_BY_STORE_ID)
    @Permission("MERCHANT:READ")
    public SchedulePackageFilesResponse fetchSchedulePackageFilesByStoreId(@RequestBody @Valid SchedulePackageFilesGetRequest request){
        return schedulePackageFilesService.fetchSchedulePackageFilesByStoreId(request);
    }

    // POS Device API: fetch terminal package files (skipped per specification)
    @PostMapping(GET_TERMINAL_PACKAGE_FILES)
    public SchedulePackageFilesResponse fetchSchedulePackageFilesForTerminal(@RequestBody @Valid SchedulePackageFilesForTerminalRequest request){
        return schedulePackageFilesService.fetchSchedulePackageFilesForTerminal(request);
    }

    // POS Device API: update package file acknowledgement (skipped per specification)
    @PostMapping(UPDATE_PACKAGE_FILES_ACKNOWLEDGEMENT)
    public SchedulePackageFilesResponse updateSchedulePackageFilesAcknowledgement(@RequestBody @Valid CommonScheduleAckRequest request){
        return schedulePackageFilesService.updateSchedulePackageFilesAcknowledgement(request);
    }

}
