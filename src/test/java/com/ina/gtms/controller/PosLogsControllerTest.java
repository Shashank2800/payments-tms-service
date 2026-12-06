package com.ina.gtms.controller;

import com.ina.gtms.model.poslogs.PosLogsCreateRequest;
import com.ina.gtms.model.poslogs.PosLogsGetBySerialNumberRequest;
import com.ina.gtms.model.poslogs.PosLogsResponse;
import com.ina.gtms.service.PosLogsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PosLogsControllerTest {

    @Mock
    private PosLogsService posLogsService;

    @InjectMocks
    private PosLogsController posLogsController;

    @Test
    void testAddPosLogs(){
        PosLogsCreateRequest request = getPosLogsCreateRequest();
        when(posLogsService.addPosLogs(any())).thenReturn(getPosLogsResponse(getPosLogs()));
        PosLogsResponse response =posLogsController.addPosLogs(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchPosLogsBySerialNumber(){
        PosLogsGetBySerialNumberRequest request = getPosLogsGetBySerialNumberRequest();
        when(posLogsService.fetchPosLogsBySerialNumber(any())).thenReturn(getPosLogsResponse(List.of(getPosLogs())));
        PosLogsResponse response =posLogsController.fetchPosLogsBySerialNumber(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
