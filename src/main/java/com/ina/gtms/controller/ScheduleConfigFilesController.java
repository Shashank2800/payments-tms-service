package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesGetRequest;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesDeleteRequest;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesResponse;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesCreateRequest;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesUpdateRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduleconfigfiles.ScheduleConfigFilesForTerminalRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ScheduleConfigFilesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_SCHEDULE_CONFIG_FILES;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_CREATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_GET_BY_ID;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_GET_BY_STORE_ID;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_UPDATE;
import static com.ina.gtms.constants.ApiConstants.SCHEDULE_CONFIG_FILES_DELETE;
import static com.ina.gtms.constants.ApiConstants.GET_TERMINAL_CONFIG_FILES;
import static com.ina.gtms.constants.ApiConstants.UPDATE_CONFIG_FILES_ACKNOWLEDGEMENT;

@RestController
@RequestMapping(API_ROOT_TMS_SCHEDULE_CONFIG_FILES + "/")
public class ScheduleConfigFilesController {

    private final ScheduleConfigFilesService scheduleConfigFilesService;

    @Autowired
    public ScheduleConfigFilesController(ScheduleConfigFilesService scheduleConfigFilesService) {
        this.scheduleConfigFilesService = scheduleConfigFilesService;
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_CREATE)
    @Permission("MERCHANT:CREATE")
    public ScheduleConfigFilesResponse addScheduleConfigFiles(@RequestBody @Valid ScheduleConfigFilesCreateRequest request){
        return scheduleConfigFilesService.addScheduleConfigFiles(request);
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_GET_BY_ID)
    @Permission("MERCHANT:READ")
    public ScheduleConfigFilesResponse fetchScheduleConfigFilesById(@RequestBody @Valid ScheduleConfigFilesGetRequest request){
        return scheduleConfigFilesService.fetchScheduleConfigFilesById(request);
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public ScheduleConfigFilesResponse updateScheduleConfigFiles(@RequestBody @Valid ScheduleConfigFilesUpdateRequest request){
        return scheduleConfigFilesService.updateScheduleConfigFiles(request);
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_DELETE)
    @Permission("MERCHANT:DELETE")
    public ScheduleConfigFilesResponse deleteScheduleConfigFiles(@RequestBody @Valid ScheduleConfigFilesDeleteRequest request){
        return scheduleConfigFilesService.deleteScheduleConfigFiles(request);
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_GET_ALL)
    @Permission("MERCHANT:READ")
    public ScheduleConfigFilesResponse fetchAllScheduleConfigFiles(@RequestBody @Valid PaginationRequest request){
        return scheduleConfigFilesService.fetchAllScheduleConfigFiles(request);
    }

    @PostMapping(SCHEDULE_CONFIG_FILES_GET_BY_STORE_ID)
    @Permission("MERCHANT:READ")
    public ScheduleConfigFilesResponse fetchScheduleConfigFilesByStoreId(@RequestBody @Valid ScheduleConfigFilesGetRequest request){
        return scheduleConfigFilesService.fetchScheduleConfigFilesByStoreId(request);
    }

    @PostMapping(GET_TERMINAL_CONFIG_FILES)
    public ScheduleConfigFilesResponse fetchScheduleConfigFilesForTerminal(@RequestBody @Valid ScheduleConfigFilesForTerminalRequest request){
        return scheduleConfigFilesService.fetchScheduleConfigFilesForTerminal(request);
    }

    @PostMapping(UPDATE_CONFIG_FILES_ACKNOWLEDGEMENT)
    public ScheduleConfigFilesResponse updateScheduleConfigFilesAcknowledgement(@RequestBody @Valid CommonScheduleAckRequest request){
        return scheduleConfigFilesService.updateScheduleConfigFilesAcknowledgement(request);
    }

}
