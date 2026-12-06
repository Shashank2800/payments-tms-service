package com.ina.gtms.controller;

import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.schedule.*;
import com.ina.gtms.service.ScheduledParameterMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getGtmsCommonRequest;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getBulkIdsInfo;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getGetBySerialNumberRequest;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class ScheduleParameterControllerTest {

    @Mock
    private ScheduledParameterMngService scheduledParameterMngService;

    @InjectMocks
    private ScheduleParameterController scheduleParameterController;

    @Test
    void createScheduleParameter() {
        CreateScheduledParameterRequest scheduleParameterRequest = new CreateScheduledParameterRequest();
        scheduleParameterRequest.setApiInContext(getApiInContext());
        scheduleParameterRequest.setScheduledParameterInfo(new ScheduledParameterInfo());
        when(scheduledParameterMngService.createScheduleParameter(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse response = scheduleParameterController
                .createScheduleParameter(scheduleParameterRequest);
        assertNotNull(response);
    }

    private ScheduledParameterRequest getScheduleParameterRequest() {
        ScheduledParameterRequest scheduledParameterRequest = new ScheduledParameterRequest();
        scheduledParameterRequest.setApiInContext(getApiInContext());
        return scheduledParameterRequest;
    }

    @Test
    void updateScheduleParameter() {
        ScheduledParameterRequest scheduleParameterRequest = getScheduleParameterRequest();
        when(scheduledParameterMngService.updateScheduleParameter(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse updateResponse = scheduleParameterController
                .updateScheduleParameter(scheduleParameterRequest);
        assertNotNull(updateResponse);
    }

    @Test
    void deleteScheduleParameter() {
        DeleteScheduledParameterRequest scheduleParameterRequest = new DeleteScheduledParameterRequest();
        scheduleParameterRequest.setScheduledParameterIds(getBulkIdsInfo());
        scheduleParameterRequest.setApiInContext(getApiInContext());
        when(scheduledParameterMngService.deleteScheduleParameter(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse delResponse = scheduleParameterController
                .deleteScheduleParameter(scheduleParameterRequest);
        assertNotNull(delResponse);
    }

    @Test
    void selectScheduleParameter() {
        GetScheduledParameterRequest scheduleParameterRequest = new GetScheduledParameterRequest();
        scheduleParameterRequest.setApiInContext(getApiInContext());
        scheduleParameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());

        when(scheduledParameterMngService.selectScheduleParameter(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse getResponse = scheduleParameterController
                .selectScheduleParameter(scheduleParameterRequest);
        assertNotNull(getResponse);
    }

    @Test
    void getAllMerchantRelatedParameters() {
        GetMerchantAssociatedScheduledParameterRequest scheduleParameterRequest = new GetMerchantAssociatedScheduledParameterRequest();
        scheduleParameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        scheduleParameterRequest.setApiInContext(getApiInContext());
        when(scheduledParameterMngService.getAllMerchantRelatedParameters(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse getMerchantRelatedParamResponse = scheduleParameterController
                .getAllMerchantRelatedParameters(scheduleParameterRequest);
        assertNotNull(getMerchantRelatedParamResponse);
    }

    @Test
    void getAllScheduleParameters() {
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(scheduledParameterMngService.getAllScheduleParameters(request))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse getAllRes = scheduleParameterController
                .getAllScheduleParameters(request);
        assertNotNull(getAllRes);
    }

    @Test
    void getTerminalParameters() {
        GetBySerialNumberRequest scheduleParameterRequest = getGetBySerialNumberRequest();
        when(scheduledParameterMngService.getTerminalParameters(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse getTerminalParamsRes = scheduleParameterController
                .getTerminalParameters(scheduleParameterRequest);
        assertNotNull(getTerminalParamsRes);
    }

    @Test
    void updateAcknowledge() {
        CommonScheduleAckRequest scheduleParameterRequest = new CommonScheduleAckRequest();
        scheduleParameterRequest.setApiInContext(getApiInContext());
        scheduleParameterRequest.setSerialNumber("test-serial-number");
        when(scheduledParameterMngService.updateAcknowledge(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse updateAckResponse = scheduleParameterController
                .updateAcknowledge(scheduleParameterRequest);
        assertNotNull(updateAckResponse);
    }

    @Test
    void getAllStoreRelatedParameters() {
        GetStoreAssociatedScheduledParameterRequest scheduleParameterRequest = new GetStoreAssociatedScheduledParameterRequest();
        scheduleParameterRequest.setApiInContext(getApiInContext());
        scheduleParameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(scheduledParameterMngService.getAllStoreRelatedParameters(scheduleParameterRequest))
                .thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse getAllStoreRelatedParamsRes = scheduleParameterController
                .getAllStoreRelatedParameters(scheduleParameterRequest);
        assertNotNull(getAllStoreRelatedParamsRes);
    }

    @Test
    void testFetchBySerialNumber(){
        GetBySerialNumberRequest request = getGetBySerialNumberRequest();
        when(scheduledParameterMngService.fetchBySerialNumber(any())).thenReturn(new ScheduledParameterResponse());
        ScheduledParameterResponse response = scheduleParameterController.fetchBySerialNumber(request);
        assertNotNull(response);
    }

}