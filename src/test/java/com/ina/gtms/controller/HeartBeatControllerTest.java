package com.ina.gtms.controller;

import com.ina.gtms.model.heartbeat.HeartBeatRequest;
import com.ina.gtms.model.heartbeat.HeartBeatResponse;
import com.ina.gtms.service.HeartBeatService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getHeartBeatResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HeartBeatControllerTest {

    @Mock
    private HeartBeatService heartBeatService;

    @InjectMocks
    private HeartBeatController heartBeatController;

    @Test
    void create() {
        assertNotNull(heartBeatController);
        HeartBeatRequest heartBeatRequest = new HeartBeatRequest();
        heartBeatRequest.setApiInContext(getApiInContext());
        when(heartBeatService.heartBeat(heartBeatRequest))
                .thenReturn(getHeartBeatResponse(heartBeatRequest));
        HeartBeatResponse heartBeatResponse = heartBeatController.create(heartBeatRequest);
        assertNotNull(heartBeatResponse);
        assertEquals(heartBeatRequest.getApiInContext().getInputRefId(), heartBeatResponse.getApiOutContext().getOutputRefId());
    }
}