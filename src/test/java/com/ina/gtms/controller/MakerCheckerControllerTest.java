package com.ina.gtms.controller;

import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.maxdevicecountrequest.ApproveOrRejectRequest;
import com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountRequestResponse;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountUpdateRequest;
import com.ina.gtms.model.maxdevicecountrequest.UpdateStoreMaxDeviceCountRequest;
import com.ina.gtms.model.maxrkicountrequest.ApproveOrRejectRequestForRki;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountRequestResponse;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountUpdateRequest;
import com.ina.gtms.service.MaxDeviceCountRequestService;
import com.ina.gtms.service.MaxRkiCountRequestService;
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
class MakerCheckerControllerTest {

    @Mock
    MaxDeviceCountRequestService maxDeviceCountRequestService;

    @Mock
    MaxRkiCountRequestService maxRkiCountRequestService;

    @Mock
    InaPayMessages messages;

    @InjectMocks
    MakerCheckerController makerCheckerController;

    @Test
    void testMaxDeviceCountUpdate(){
        MaxDeviceCountUpdateRequest request = getMaxDeviceCountUpdateRequest();
        when(maxDeviceCountRequestService.maxDeviceCountUpdate(any())).thenReturn(getMaxDeviceCountRequestResponse(getMaxDeviceCountRequestDetails()));
        MaxDeviceCountRequestResponse response = makerCheckerController.maxDeviceCountUpdate(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteDevicesToReduceMaxDeviceCount(){
        CommonDeviceListRequest request = getCommonDeviceListRequest();
        BulkJobStatusResponse mockResponse = new BulkJobStatusResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        mockResponse.setApiOutContext(apiOutContext);
        when(maxDeviceCountRequestService.processBulkDeleteDevicesToReduceMaxDeviceCount(any())).thenReturn(mockResponse);
        BulkJobStatusResponse response = makerCheckerController.deleteDevicesToReduceMaxDeviceCount(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateStoresToReduceMaxDeviceCount(){
        UpdateStoreMaxDeviceCountRequest request = getUpdateStoreMaxDeviceCountRequest();
        BulkJobStatusResponse mockResponse = new BulkJobStatusResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        mockResponse.setApiOutContext(apiOutContext);
        when(maxDeviceCountRequestService.processBulkUpdateStoresToReduceMaxDeviceCount(any())).thenReturn(mockResponse);
        BulkJobStatusResponse response = makerCheckerController.updateStoresToReduceMaxDeviceCount(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllMaxDeviceCountRequests(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(any(PaginationRequest.class))).thenReturn(getMaxDeviceCountRequestResponse(getMaxDeviceCountUpdateRequest()));
        MaxDeviceCountRequestResponse response = makerCheckerController.fetchAllMaxDeviceCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllPendingMaxDeviceCountRequests(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxDeviceCountRequestService.fetchAllPendingMaxDeviceCountRequests(any())).thenReturn(getMaxDeviceCountRequestResponse(getMaxDeviceCountUpdateRequest()));
        MaxDeviceCountRequestResponse response = makerCheckerController.fetchAllPendingMaxDeviceCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testCheckWhetherDeviceRequestExist(){
        CheckWhetherDeviceRequestExistRequest request = getCheckWhetherDeviceRequestExistRequest();
        MaxDeviceCountRequestResponse mockResponse = getMaxDeviceCountRequestResponse(null);
        mockResponse.setIsMaxDeviceRequestExists(true);
        when(maxDeviceCountRequestService.checkWhetherDeviceRequestExist(any())).thenReturn(mockResponse);
        MaxDeviceCountRequestResponse response = makerCheckerController.checkWhetherDeviceRequestExist(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertEquals(Boolean.TRUE, response.getIsMaxDeviceRequestExists());
    }

    @Test
    void testApproveOrRejectMaxDeviceCountRequest(){
        ApproveOrRejectRequest request = getApproveOrRejectRequest();
        when(maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(any())).thenReturn(getMaxDeviceCountRequestResponse(getMaxDeviceCountRequestDetails()));
        MaxDeviceCountRequestResponse response = makerCheckerController.approveOrRejectMaxDeviceCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testMaxRkiCountUpdate(){
        MaxRkiCountUpdateRequest request = getMaxRkiCountUpdateRequest();
        when(maxRkiCountRequestService.maxRkiCountUpdate(any())).thenReturn(getMaxRkiCountRequestResponse(getMaxDeviceCountRequestDetails()));
        MaxRkiCountRequestResponse response = makerCheckerController.maxRkiCountUpdate(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllMaxRkiCountRequests(){
        PaginationRequest request = new PaginationRequest();
        request.setApiInContext(getApiInContext());
        when(maxRkiCountRequestService.fetchAllMaxRkiCountRequests(any(PaginationRequest.class))).thenReturn(getMaxRkiCountRequestResponse(getMaxDeviceCountUpdateRequest()));
        MaxRkiCountRequestResponse response = makerCheckerController.fetchAllMaxRkiCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testFetchAllPendingMaxRkiCountRequests(){
        Request request = new Request();
        request.setApiInContext(getApiInContext());
        when(maxRkiCountRequestService.fetchAllPendingMaxRkiCountRequests(any())).thenReturn(getMaxRkiCountRequestResponse(getMaxDeviceCountUpdateRequest()));
        MaxRkiCountRequestResponse response = makerCheckerController.fetchAllPendingMaxRkiCountRequests(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testApproveOrRejectMaxRkiCountRequest(){
        ApproveOrRejectRequestForRki request = getApproveOrRejectRequestForRki();
        when(maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(any())).thenReturn(getMaxRkiCountRequestResponse(getMaxRkiCountRequestDetails()));
        MaxRkiCountRequestResponse response = makerCheckerController.approveOrRejectMaxRkiCountRequest(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }


}
