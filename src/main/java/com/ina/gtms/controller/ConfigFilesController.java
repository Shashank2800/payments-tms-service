package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.configfiles.ConfigFilesResponse;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.configfiles.ConfigFilesUpdateRequest;
import com.ina.gtms.model.configfiles.ConfigFilesCreateRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ConfigFilesService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_CONFIG_FILES;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_CREATE;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_GET_BY_ID;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_UPDATE;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_DELETE;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.CONFIG_FILES_GET_BY_MERCHANT_ID;

@RestController
@RequestMapping(API_ROOT_TMS_CONFIG_FILES +"/")
public class ConfigFilesController {

    private final ConfigFilesService configFilesService;

    @Autowired
    public ConfigFilesController(ConfigFilesService configFilesService) {
        this.configFilesService = configFilesService;
    }

    @PostMapping(CONFIG_FILES_CREATE)
    @Permission("MERCHANT:CREATE")
    public ConfigFilesResponse addConfigFiles(@RequestBody @Valid ConfigFilesCreateRequest request){
        return configFilesService.addConfigFiles(request);
    }

    @PostMapping(CONFIG_FILES_GET_BY_ID)
    @Permission("MERCHANT:READ")
    public ConfigFilesResponse fetchConfigFilesById(@RequestBody @Valid GetRequest request){
        return configFilesService.fetchConfigFilesById(request);
    }

    @PostMapping(CONFIG_FILES_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public ConfigFilesResponse updateConfigFiles(@RequestBody @Valid ConfigFilesUpdateRequest request){
        return configFilesService.updateConfigFiles(request);
    }

    @PostMapping(CONFIG_FILES_DELETE)
    @Permission("MERCHANT:DELETE")
    public ConfigFilesResponse deleteConfigFiles(@RequestBody @Valid CommonDeleteRequest request){
        return configFilesService.deleteConfigFiles(request);
    }

    @PostMapping(CONFIG_FILES_GET_ALL)
    @Permission("MERCHANT:READ")
    public ConfigFilesResponse fetchAllConfigFiles(@RequestBody @Valid Request request){
        return configFilesService.fetchAllConfigFiles(request);
    }

    @PostMapping(CONFIG_FILES_GET_BY_MERCHANT_ID)
    @Permission("MERCHANT:READ")
    public ConfigFilesResponse fetchConfigFilesByMerchantId(@RequestBody @Valid GetRequest request){
        return configFilesService.fetchConfigFilesByMerchantId(request);
    }

}
