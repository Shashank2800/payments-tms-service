package com.ina.gtms.controller;

import com.ina.common.model.ApiOutContext;
import com.ina.common.model.CommonResponse;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceBlockRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceRequest;
import com.ina.gtms.model.device.*;
import com.ina.gtms.service.DeviceMngService;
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
class DeviceMngControllerTest {

    @Mock
    private DeviceMngService deviceMngService;

    @InjectMocks
    private DeviceMngController deviceMngController;

    @Test
    void testAddApi() {
        assertNotNull(deviceMngController);
        DeviceRequest request = new DeviceRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.addDevice(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.addDevice(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testUpdateApi() {
        assertNotNull(deviceMngController);
        DeviceUpdateRequest request = new DeviceUpdateRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        request.setDeviceInfo(getDeviceInfo());
        when(deviceMngService.updateDevice(request)).thenReturn(getDeviceResponse(request));
        CommonResponse response = deviceMngController.updateDevice(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testSwapApi() {
        assertNotNull(deviceMngController);
        DeviceSwapRequest request = new DeviceSwapRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        request.setTerminalId("98765432");
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(deviceMngService.swapDevice(request)).thenReturn(getDeviceResponse(request));
        CommonResponse response = deviceMngController.swapDevice(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testSelectApi() {
        assertNotNull(deviceMngController);
        GetDeviceRequest request = new GetDeviceRequest();
        request.setApiInContext(getApiInContext());
        request.setGtmsCommonRequest(getGtmsCommonRequest());
        when(deviceMngService.getDevice(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getDevice(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteApi() {
        assertNotNull(deviceMngController);
        CommonDeleteRequest request = getCommonDeleteRequest();
        when(deviceMngService.deleteDevice(request)).thenReturn(getDeviceResponse(request));
        CommonResponse response = deviceMngController.deleteDevice(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetDeviceBySNoApi() {
        assertNotNull(deviceMngController);
        GetDevicePOSRequest request = new GetDevicePOSRequest();
        request.setApiInContext(getApiInContext());
        request.setSerialNumber("123456789");
        when(deviceMngService.getDeviceBySNo(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getDeviceBySNo(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeviceBySNoForPos() {
        assertNotNull(deviceMngController);
        GetDevicePOSRequest request = new GetDevicePOSRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.getDeviceBySNoForPos(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getDeviceBySNoForPos(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllDevices() {
        assertNotNull(deviceMngController);
        GetAllDeviceRequest request = new GetAllDeviceRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.getAllDevices(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getAllDevices(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllDevicesByMerchantId() {
        assertNotNull(deviceMngController);
        GetMerchantAssociatedDevicesRequest request = new GetMerchantAssociatedDevicesRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.getAllDevicesByMerchantId(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getAllDevicesByMerchantId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllDevicesByStoreId() {
        assertNotNull(deviceMngController);
        GetStoreAssociatedDevicesRequest request = new GetStoreAssociatedDevicesRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.getAllDevicesByStoreId(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getAllDevicesByStoreId(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetAllDeviceModelMerchantStoreAndAcquirerCounts() {
        assertNotNull(deviceMngController);
        GetAllCountsAssociatedDeviceRequest request = new GetAllCountsAssociatedDeviceRequest();
        request.setApiInContext(getApiInContext());
        when(deviceMngService.getAllDeviceModelMerchantStoreAndAcquirerCounts(request)).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getAllDeviceModelMerchantStoreAndAcquirerCounts(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testBulkDeviceCreation() {
        assertNotNull(deviceMngController);
        BulkDeviceRequest request = new BulkDeviceRequest();
        request.setApiInContext(getApiInContext());
        request.setBulkDeviceInfoList(getBulkDeviceInfo());
        BulkJobStatusResponse mockResponse = new BulkJobStatusResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        mockResponse.setApiOutContext(apiOutContext);
        when(deviceMngService.processBulkDeviceCreation(request)).thenReturn(mockResponse);
        BulkJobStatusResponse response = deviceMngController.bulkDeviceCreation(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testBlockOrUnBlockBulkDevices(){
        BulkDeviceBlockRequest request = getBulkDeviceBlockRequest();
        BulkJobStatusResponse mockResponse = new BulkJobStatusResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        mockResponse.setApiOutContext(apiOutContext);
        when(deviceMngService.processBulkBlockOrUnBlock(any())).thenReturn(mockResponse);
        BulkJobStatusResponse response = deviceMngController.blockOrUnBlockBulkDevices(request);
        assertNotNull(response);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testGetFcmAccessTokenAndSave(){
        PushFcmAccessTokenRequest request = getPushFcmAccessTokenRequest();
        when(deviceMngService.getFcmAccessTokenAndSave(any())).thenReturn(getDeviceResponse(request));
        DeviceResponse response = deviceMngController.getFcmAccessTokenAndSave(request);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertNotNull(response);
    }

    @Test
    void testDeleteBulkDevice(){
        CommonDeviceListRequest request = getCommonDeviceListRequest();
        BulkJobStatusResponse mockResponse = new BulkJobStatusResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setOutputRefId(request.getApiInContext().getInputRefId());
        mockResponse.setApiOutContext(apiOutContext);
        when(deviceMngService.processBulkDeviceDeletion(any())).thenReturn(mockResponse);
        BulkJobStatusResponse response = deviceMngController.deleteBulkDevice(request);
        assertEquals(request.getApiInContext().getInputRefId(), response.getApiOutContext().getOutputRefId());
        assertNotNull(response);
    }

}