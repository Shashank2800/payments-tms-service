package com.ina.gtms.controller;


import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduleconfigfiles.*;
import com.ina.gtms.service.ScheduleConfigFilesService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleConfigFilesControllerTest {

    @Mock
    private ScheduleConfigFilesService scheduleConfigFilesService;

    @InjectMocks
    private ScheduleConfigFilesController scheduleConfigFilesController;

    @Test
    void testAddScheduleConfigFiles(){
        ScheduleConfigFilesCreateRequest request = getScheduleConfigFilesCreateRequest();
        when(scheduleConfigFilesService.addScheduleConfigFiles(any())).thenReturn(getScheduleConfigFilesResponse("null"));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.addScheduleConfigFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleConfigFilesById(){
        ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(scheduleConfigFilesService.fetchScheduleConfigFilesById(request))
                .thenReturn(getScheduleConfigFilesResponse(getScheduleConfigFiles()));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.fetchScheduleConfigFilesById(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleConfigFiles(){
        ScheduleConfigFilesUpdateRequest request = getScheduleConfigFilesUpdateRequest();
        when(scheduleConfigFilesService.updateScheduleConfigFiles(any()))
                .thenReturn(getScheduleConfigFilesResponse(getScheduleConfigFiles()));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.updateScheduleConfigFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteScheduleConfigFiles(){
        ScheduleConfigFilesDeleteRequest request = getScheduleConfigFilesDeleteRequest();
        when(scheduleConfigFilesService.deleteScheduleConfigFiles(any()))
                .thenReturn(getScheduleConfigFilesResponse(""));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.deleteScheduleConfigFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllScheduleConfigFiles(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(scheduleConfigFilesService.fetchAllScheduleConfigFiles(request))
                .thenReturn(getScheduleConfigFilesResponse(getScheduleConfigFiles()));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.fetchAllScheduleConfigFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchConfigFilesByStoreId(){
        ScheduleConfigFilesGetRequest request = new ScheduleConfigFilesGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(scheduleConfigFilesService.fetchScheduleConfigFilesByStoreId(request))
                .thenReturn(getScheduleConfigFilesResponse(getScheduleConfigFiles()));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.fetchScheduleConfigFilesByStoreId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleConfigFilesForTerminal(){
        ScheduleConfigFilesForTerminalRequest request = new ScheduleConfigFilesForTerminalRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        when(scheduleConfigFilesService.fetchScheduleConfigFilesForTerminal(any()))
                .thenReturn(getScheduleConfigFilesResponse(getScheduleConfigFiles()));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.fetchScheduleConfigFilesForTerminal(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleConfigFilesAcknowledgement(){
        CommonScheduleAckRequest request = new CommonScheduleAckRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        when(scheduleConfigFilesService.updateScheduleConfigFilesAcknowledgement(any()))
                .thenReturn(getScheduleConfigFilesResponse(null));
        ScheduleConfigFilesResponse response = scheduleConfigFilesController.updateScheduleConfigFilesAcknowledgement(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
