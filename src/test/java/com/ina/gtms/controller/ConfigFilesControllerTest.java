package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.configfiles.ConfigFilesUpdateRequest;
import com.ina.gtms.model.configfiles.ConfigFilesInfo;
import com.ina.gtms.model.configfiles.ConfigFilesResponse;
import com.ina.gtms.model.configfiles.ConfigFilesCreateRequest;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.service.ConfigFilesService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConfigFilesControllerTest {

    @Mock
    private ConfigFilesService configFilesService;

    @InjectMocks
    private ConfigFilesController configFilesController;

    @Test
    void testAddConfigFiles(){
        ConfigFilesCreateRequest configFilesCreateRequest = new ConfigFilesCreateRequest();
        configFilesCreateRequest.setApiInContext(getApiInContext());
        configFilesCreateRequest.setConfigFilesInfo(ConfigFilesInfo.builder().merchantId(String.valueOf(UUID.randomUUID())).configInfo("information").build());
        when(configFilesService.addConfigFiles(configFilesCreateRequest)).thenReturn(getConfigFilesResponse("null"));
        ConfigFilesResponse response = configFilesController.addConfigFiles(configFilesCreateRequest);
        assertNotNull(response);
        assertEquals(configFilesCreateRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesById(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(configFilesService.fetchConfigFilesById(getRequest)).thenReturn(getConfigFilesResponse(getConfigFiles()));
        ConfigFilesResponse response = configFilesController.fetchConfigFilesById(getRequest);
        assertNotNull(response);
        assertNotNull(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateConfigFiles(){
        ConfigFilesUpdateRequest configFilesUpdateRequest = getConfigFilesUpdateRequest();
        when(configFilesService.updateConfigFiles(configFilesUpdateRequest)).thenReturn(getConfigFilesResponse(getConfigFiles()));
        ConfigFilesResponse response = configFilesController.updateConfigFiles(configFilesUpdateRequest);
        assertNotNull(response);
        assertNotNull(configFilesUpdateRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteConfigFiles(){
        CommonDeleteRequest configFilesDeleteRequest = getCommonDeleteRequest();
        when(configFilesService.deleteConfigFiles(configFilesDeleteRequest)).thenReturn(getConfigFilesResponse(""));
        ConfigFilesResponse response = configFilesController.deleteConfigFiles(configFilesDeleteRequest);
        assertNotNull(response);
        assertNotNull(configFilesDeleteRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllConfigFiles(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(configFilesService.fetchAllConfigFiles(request)).thenReturn(getConfigFilesResponse(""));
        ConfigFilesResponse response = configFilesController.fetchAllConfigFiles(request);
        assertNotNull(response);
        assertNotNull(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesByMerchantId(){
        GetRequest getRequest = new GetRequest();
        getRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        getRequest.setApiInContext(getApiInContext());
        when(configFilesService.fetchConfigFilesByMerchantId(getRequest)).thenReturn(getConfigFilesResponse(getConfigFiles()));
        ConfigFilesResponse response = configFilesController.fetchConfigFilesByMerchantId(getRequest);
        assertNotNull(response);
        assertNotNull(getRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
