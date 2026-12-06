package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.scheduledeviceactions.*;
import com.ina.gtms.service.ScheduleDeviceActionsService;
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
class ScheduleDeviceActionsControllerTest {

    @Mock
    private ScheduleDeviceActionsService scheduleDeviceActionsService;

    @InjectMocks
    private ScheduleDeviceActionsController scheduleDeviceActionsController;

    @Test
    void testAddScheduleDeviceActions() {
        ScheduleDeviceActionsCreateRequest request = getScheduleDeviceActionsCreateRequest();
        when(scheduleDeviceActionsService.addScheduleDeviceActions(any()))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.addScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleDeviceActionsById() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        when(scheduleDeviceActionsService.fetchScheduleDeviceActionsById(request))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.fetchScheduleDeviceActionsById(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleDeviceActions() {
        ScheduleDeviceActionsUpdateRequest request = getScheduleDeviceActionsUpdateRequest();
        when(scheduleDeviceActionsService.updateScheduleDeviceActions(any()))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.updateScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteScheduleDeviceActions() {
        ScheduleDeviceActionsDeleteRequest request = getScheduleDeviceActionsDeleteRequest();
        when(scheduleDeviceActionsService.deleteScheduleDeviceActions(any()))
                .thenReturn(getScheduleDeviceActionsResponse(""));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.deleteScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllScheduleDeviceActions() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(scheduleDeviceActionsService.fetchAllScheduleDeviceActions(request))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.fetchAllScheduleDeviceActions(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchScheduleDeviceActionsByStoreId() {
        ScheduleDeviceActionsGetRequest request = getScheduleDeviceActionsGetRequest();
        when(scheduleDeviceActionsService.fetchScheduleDeviceActionsByStoreId(request))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.fetchScheduleDeviceActionsByStoreId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleDeviceActionsAcknowledgement() {
        CommonScheduleAckRequest request = getCommonScheduleAckRequest();
        when(scheduleDeviceActionsService.updateScheduleDeviceActionsAcknowledgement(any()))
                .thenReturn(getScheduleDeviceActionsResponse(getScheduleDeviceActions()));
        ScheduleDeviceActionsResponse response = scheduleDeviceActionsController.updateScheduleDeviceActionsAcknowledgement(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
