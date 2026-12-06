package com.ina.gtms.controller;


import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedulepackagefiles.*;
import com.ina.gtms.service.SchedulePackageFilesService;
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
class SchedulePackageFilesControllerTest {

    @Mock
    private SchedulePackageFilesService schedulePackageFilesService;

    @InjectMocks
    private SchedulePackageFilesController schedulePackageFilesController;

    @Test
    void testAddSchedulePackageFiles(){
        SchedulePackageFilesCreateRequest request = getSchedulePackageFilesCreateRequest();
        when(schedulePackageFilesService.addSchedulePackageFiles(any())).thenReturn(getSchedulePackageFilesResponse("null"));
        SchedulePackageFilesResponse response = schedulePackageFilesController
                .addSchedulePackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchSchedulePackageFilesById(){
        SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(schedulePackageFilesService.fetchSchedulePackageFilesById(request))
                .thenReturn(getSchedulePackageFilesResponse(getSchedulePackageFiles()));
        SchedulePackageFilesResponse response = schedulePackageFilesController.fetchSchedulePackageFilesById(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateSchedulePackageFiles(){
        SchedulePackageFilesUpdateRequest request = getSchedulePackageFilesUpdateRequest();
        when(schedulePackageFilesService.updateSchedulePackageFiles(any()))
                .thenReturn(getSchedulePackageFilesResponse(getSchedulePackageFiles()));
        SchedulePackageFilesResponse response = schedulePackageFilesController
                .updateSchedulePackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteSchedulePackageFiles(){
        SchedulePackageFilesDeleteRequest request = getSchedulePackageFilesDeleteRequest();
        when(schedulePackageFilesService.deleteSchedulePackageFiles(any()))
                .thenReturn(getSchedulePackageFilesResponse(""));
        SchedulePackageFilesResponse response = schedulePackageFilesController.deleteSchedulePackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllSchedulePackageFiles(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(schedulePackageFilesService.fetchAllSchedulePackageFiles(request))
                .thenReturn(getSchedulePackageFilesResponse(getSchedulePackageFiles()));
        SchedulePackageFilesResponse response = schedulePackageFilesController.fetchAllSchedulePackageFiles(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPackageFilesByStoreId(){
        SchedulePackageFilesGetRequest request = new SchedulePackageFilesGetRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(schedulePackageFilesService.fetchSchedulePackageFilesByStoreId(request))
                .thenReturn(getSchedulePackageFilesResponse(getSchedulePackageFiles()));
        SchedulePackageFilesResponse response = schedulePackageFilesController.fetchSchedulePackageFilesByStoreId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchSchedulePackageFilesForTerminal(){
        SchedulePackageFilesForTerminalRequest request = new SchedulePackageFilesForTerminalRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        when(schedulePackageFilesService.fetchSchedulePackageFilesForTerminal(any()))
                .thenReturn(getSchedulePackageFilesResponse(getSchedulePackageFiles()));
        SchedulePackageFilesResponse response = schedulePackageFilesController.fetchSchedulePackageFilesForTerminal(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateSchedulePackageFilesAcknowledgement(){
        CommonScheduleAckRequest request = new CommonScheduleAckRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        when(schedulePackageFilesService.updateSchedulePackageFilesAcknowledgement(any()))
                .thenReturn(getSchedulePackageFilesResponse(null));
        SchedulePackageFilesResponse response = schedulePackageFilesController.updateSchedulePackageFilesAcknowledgement(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
