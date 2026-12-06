package com.ina.gtms.bulkjob.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.model.GetBulkJobStatusRequest;
import com.ina.gtms.bulkjob.service.BulkJobService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BulkJobControllerTest {

    @Mock
    private BulkJobService bulkJobService;

    @InjectMocks
    private BulkJobController bulkJobController;

    @Test
    void testGetBulkJobStatus() {
        assertNotNull(bulkJobController);
        GetBulkJobStatusRequest request = getBulkJobStatusRequest();
        BulkJobStatusResponse mockResponse = getBulkJobStatusResponse(getBulkJobStatus());
        mockResponse.getApiOutContext().setOutputRefId(request.getApiInContext().getInputRefId());

        when(bulkJobService.getBulkJobStatus(request)).thenReturn(mockResponse);

        BulkJobStatusResponse response = bulkJobController.getBulkJobStatus(request);

        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        verify(bulkJobService).getBulkJobStatus(request);
    }
}
