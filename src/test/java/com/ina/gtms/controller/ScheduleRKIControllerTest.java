package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.schedule.GetBySerialNumberRequest;
import com.ina.gtms.model.schedulerki.*;
import com.ina.gtms.service.ScheduleRkiMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleRKIControllerTest {

    @Mock
    private ScheduleRkiMngService scheduleRkiMngService;

    @InjectMocks
    private ScheduleRKIController scheduleRkiController;

    @Test
    void testCreateScheduleRki(){
        CreateScheduledRkiRequest request = getCreateScheduledRkiRequest();
        when(scheduleRkiMngService.createScheduleRkiInfo(any())).thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.createScheduleRki(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleRkiInfo(){
        UpdateScheduledRkiRequest request = getUpdateScheduledRkiRequest();
        when(scheduleRkiMngService.updateScheduleRkiInfo(any()))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.updateScheduleRkiInfo(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteScheduleRki(){
        DeleteScheduledRkiRequest request = getDeleteScheduledRkiRequest();
        when(scheduleRkiMngService.deleteScheduleRki(any()))
                .thenReturn(getScheduleRkiResponse(""));
        ScheduleRkiResponse response = scheduleRkiController.deleteScheduleRki(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testSelectScheduleRki(){
        GetScheduledRKIRequest request = getGetScheduledRKIRequest();
        when(scheduleRkiMngService.selectScheduleRki(request))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.selectScheduleRki(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllScheduleRki(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(scheduleRkiMngService.getAllScheduleRki(request))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.getAllScheduleRki(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchBySerialNumber(){
        GetBySerialNumberRequest request = getGetBySerialNumberRequest();
        when(scheduleRkiMngService.fetchBySerialNumber(request))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.fetchBySerialNumber(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllMerchantRelatedRki(){
        GetMerchantAssociatedScheduledRKIRequest request = getGetMerchantAssociatedScheduledRKIRequest();
        when(scheduleRkiMngService.getAllMerchantRelatedRkiKeys(request))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.getAllMerchantRelatedRki(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllStoreRelatedRKi(){
        GetStoreAssociatedScheduledRKIRequest request = getGetStoreAssociatedScheduledRKIRequest();
        when(scheduleRkiMngService.getAllStoreRelatedRkiKeys(any()))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.getAllStoreRelatedRKi(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateScheduleRkiAcknowledgement(){
        RkiScheduleAckRequest request =  getRkiScheduleAckRequest();
        when(scheduleRkiMngService.updateScheduleRkiAcknowledgement(any()))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.updateScheduleRkiAcknowledgement(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetMaxRkiCountLimit() {
        GetBySerialNumberRequest request = getGetBySerialNumberRequest();
        when(scheduleRkiMngService.getMaxRkiCountLimit(any()))
                .thenReturn(getScheduleRkiResponse(getScheduleRkiKeys()));
        ScheduleRkiResponse response = scheduleRkiController.getMaxRkiCountLimit(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllRkiKeysActionStatus(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(scheduleRkiMngService.fetchAllRkiKeysActionStatus(any()))
                .thenReturn(getScheduleRkiResponse(getRkiKeysActionStatus()));
        ScheduleRkiResponse response = scheduleRkiController.fetchAllRkiKeysActionStatus(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
