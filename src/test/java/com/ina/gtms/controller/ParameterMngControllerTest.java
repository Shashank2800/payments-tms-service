package com.ina.gtms.controller;

import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.parameter.*;
import com.ina.gtms.service.ParameterMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class ParameterMngControllerTest {

    @Mock
    private ParameterMngService parameterMngService;

    @InjectMocks
    private ParameterMngController parameterMngController;

    @Test
    void createParameter() {
        ParameterCreateRequest parameterRequest = new ParameterCreateRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setParameterInfo(getParameterInfo());
        parameterRequest.setEventType(EventType.PARAMETER);
        parameterRequest.setEventSubType(EventSubType.CREATE);
        when(parameterMngService.parameterCreate(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse parameterCreate = parameterMngController.createParameter(parameterRequest);
        assertNotNull(parameterCreate);
    }

    @Test
    void getParameter() {
        ParameterGetRequest parameterRequest = new ParameterGetRequest();
        parameterRequest.setApiInContext(getApiInContext());
        parameterRequest.setGtmsCommonRequest(getGtmsCommonRequest());
        when(parameterMngService.getParameter(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse getParameter = parameterMngController.getParameter(parameterRequest);
        assertNotNull(getParameter);
    }

    @Test
    void updateParameter() {
        ParameterRequest parameterRequest = getParameterRequest();
        when(parameterMngService.updateParameter(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse updateParameter = parameterMngController.updateParameter(parameterRequest);
        assertNotNull(updateParameter);
    }

    @Test
    void deleteParameter() {
        CommonDeleteRequest parameterRequest = getCommonDeleteRequest();
        when(parameterMngService.deleteParameter(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse deleteParameter = parameterMngController.deleteParameter(parameterRequest);
        assertNotNull(deleteParameter);
    }

    @Test
    void getAllParameters() {
        ParameterGetAllRequest parameterRequest = new ParameterGetAllRequest();
        parameterRequest.setApiInContext(getApiInContext());
        when(parameterMngService.getAllParameters(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse getAllParam = parameterMngController.getAllParameters(parameterRequest);
        assertNotNull(getAllParam);
    }

    @Test
    void getParametersByMerchant() {
        ParameterGetMerchantAssociatedParameterRequest parameterRequest = new ParameterGetMerchantAssociatedParameterRequest();
        parameterRequest.setApiInContext(getApiInContext());
        when(parameterMngService.getParametersByMerchant(parameterRequest))
                .thenReturn(new ParameterResponse());
        ParameterResponse getAllMerchantParam = parameterMngController.getParametersByMerchant(parameterRequest);
        assertNotNull(getAllMerchantParam);
    }
}
