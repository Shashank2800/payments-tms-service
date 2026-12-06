package com.ina.gtms.controller;

import com.ina.common.model.Request;
import com.ina.gtms.model.weblogo.WebLogoAddRequest;
import com.ina.gtms.model.weblogo.WebLogoResponse;
import com.ina.gtms.service.WebLogoDetailsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getWebLogoAddRequest;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getWebLogoDetails;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getWebLogoResponse;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getListOfFiles;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WebLogoDetailsControllerTest {

    @Mock
    WebLogoDetailsService webLogoDetailsService;

    @InjectMocks
    WebLogoDetailsController webLogoDetailsController;

    @Test
    void testAddWebLogoDetails() throws IOException {
        WebLogoAddRequest request = getWebLogoAddRequest();
        when(webLogoDetailsService.addWebLogoDetails(any(), any())).thenReturn(getWebLogoResponse(""));
        WebLogoResponse response = webLogoDetailsController.addWebLogoDetails(request, getListOfFiles().getFirst());
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchWebLogoDetails(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(webLogoDetailsService.fetchWebLogoDetails(any())).thenReturn(getWebLogoResponse(getWebLogoDetails()));
        WebLogoResponse response = webLogoDetailsController.fetchWebLogoDetails(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

}
