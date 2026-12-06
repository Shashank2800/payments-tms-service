package com.ina.gtms.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.acquirertnx.*;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerRequest;
import com.ina.gtms.service.AcquirerTnxMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
class AcquirerTxnControllerTest {

    @Mock
    private AcquirerTnxMngService acquirerTnxMngService;

    @InjectMocks
    private AcquirerTxnController acquirerTxnController;

    @Test
    void create() {
        assertNotNull(acquirerTxnController);
        AcquirerTnxCreateRequest acquirerRequest = new AcquirerTnxCreateRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.createAcquirer(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.create(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());

    }

    @Test
    void updateAcquirer() {
        assertNotNull(acquirerTxnController);
        AcquirerTnxRequest acquirerRequest = new AcquirerTnxRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.updateAcquirer(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.updateAcquirer(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void delete() {
        assertNotNull(acquirerTxnController);
        AcquirerTnxDeleteRequest acquirerRequest = new AcquirerTnxDeleteRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.deleteAcquirer(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.delete(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void getAcquirer() {
        assertNotNull(acquirerTxnController);
        AcquirerTnxGetRequest acquirerRequest = new AcquirerTnxGetRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.getAcquirer(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.getAcquirer(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void getAllAcquirers() {
        assertNotNull(acquirerTxnController);
        AcquirerTnxGetAllRequest acquirerRequest = new AcquirerTnxGetAllRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.getAllAcquirers(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.getAllAcquirers(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void getDevicesAssociatedAcquirer() {
        assertNotNull(acquirerTxnController);
        GetDeviceAssociatedAcquirerTxns acquirerRequest = new GetDeviceAssociatedAcquirerTxns();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.getDevicesAssociatedAcquirer(acquirerRequest))
                .thenReturn(getAcquirerResponse(null));
        AcquirerTnxResponse response = acquirerTxnController.getDevicesAssociatedAcquirer(acquirerRequest);
        assertNotNull(response);
        assertEquals(acquirerRequest.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void bulkAcquirerCreation() {
        assertNotNull(acquirerTxnController);
        BulkTxnAcquirerRequest acquirerRequest = new BulkTxnAcquirerRequest();
        acquirerRequest.setApiInContext(getApiInContext());
        when(acquirerTnxMngService.processBulkAcquirerCreation(acquirerRequest))
                .thenReturn(new BulkJobStatusResponse());
        BulkJobStatusResponse response = acquirerTxnController.bulkAcquirerCreation(acquirerRequest);
        assertNotNull(response);
    }
}
