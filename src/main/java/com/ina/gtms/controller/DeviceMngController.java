package com.ina.gtms.controller;

import com.ina.common.model.CommonResponse;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceBlockRequest;
import com.ina.gtms.model.bulkupdates.bulkdevice.BulkDeviceRequest;
import com.ina.gtms.model.device.*;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.DeviceMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_DEVICE;
import static com.ina.gtms.constants.ApiConstants.DEVICE_CREATE;
import static com.ina.gtms.constants.ApiConstants.DEVICE_UPDATE;
import static com.ina.gtms.constants.ApiConstants.DEVICE_SELECT;
import static com.ina.gtms.constants.ApiConstants.DEVICE_DELETE;
import static com.ina.gtms.constants.ApiConstants.DEVICE_SWAP;
import static com.ina.gtms.constants.ApiConstants.DEVICE_GET_BY_SERIAL_NUMBER;
import static com.ina.gtms.constants.ApiConstants.DEVICE_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.DEVICES_GET_ALL_BY_MERCHANT_ID;
import static com.ina.gtms.constants.ApiConstants.DEVICE_BULK_CREATE;
import static com.ina.gtms.constants.ApiConstants.DEVICES_GET_ALL_BY_STORE_ID;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_COUNTS;
import static com.ina.gtms.constants.ApiConstants.REGISTER_DEVICE_FOR_POS;
import static com.ina.gtms.constants.ApiConstants.DEVICE_BULK_BLOCK_OR_UNBLOCK;
import static com.ina.gtms.constants.ApiConstants.PUSH_FCM_ACCESS_TOKEN;
import static com.ina.gtms.constants.ApiConstants.BULK_DELETE;

@RestController
@RequestMapping(API_ROOT_TMS_DEVICE+"/")
public class DeviceMngController {

    private final DeviceMngService deviceMngService;

    @Autowired
    public DeviceMngController(DeviceMngService deviceMngService) {
        this.deviceMngService = deviceMngService;
    }

    @PostMapping(DEVICE_CREATE)
    @Permission("DEVICE:CREATE")
    public DeviceResponse addDevice(@RequestBody @Valid DeviceRequest request) {
        return deviceMngService.addDevice(request);
    }

    @PostMapping(DEVICE_UPDATE)
    @Permission("DEVICE:UPDATE")
    public CommonResponse updateDevice(@RequestBody @Valid DeviceUpdateRequest request) {
        return deviceMngService.updateDevice(request);
    }

    @PostMapping(DEVICE_SWAP)
    @Permission("DEVICE:UPDATE")
    public CommonResponse swapDevice(@RequestBody @Valid DeviceSwapRequest request) {
        return deviceMngService.swapDevice(request);
    }

    @PostMapping(DEVICE_SELECT)
    @Permission("DEVICE:READ")
    public DeviceResponse getDevice(@RequestBody @Valid GetDeviceRequest request) {
        return deviceMngService.getDevice(request);
    }

    @PostMapping(DEVICE_DELETE)
    @Permission("DEVICE:DELETE")
    public CommonResponse deleteDevice(@RequestBody @Valid CommonDeleteRequest request) {
        return deviceMngService.deleteDevice(request);
    }

    @PostMapping(DEVICE_GET_BY_SERIAL_NUMBER)
    public DeviceResponse getDeviceBySNo(@RequestBody @Valid GetDevicePOSRequest request) {
        return deviceMngService.getDeviceBySNo(request);
    }

    @PostMapping(REGISTER_DEVICE_FOR_POS)
    public DeviceResponse getDeviceBySNoForPos(@RequestBody @Valid GetDevicePOSRequest request) {
        return deviceMngService.getDeviceBySNoForPos(request);
    }

    @PostMapping(DEVICE_GET_ALL)
    @Permission("DEVICE:READ")
    public DeviceResponse getAllDevices(@RequestBody @Valid GetAllDeviceRequest request) {
        return deviceMngService.getAllDevices(request);
    }

    @PostMapping(DEVICES_GET_ALL_BY_MERCHANT_ID)
    @Permission("DEVICE:READ")
    public DeviceResponse getAllDevicesByMerchantId(@RequestBody @Validated GetMerchantAssociatedDevicesRequest request) {
        return deviceMngService.getAllDevicesByMerchantId(request);
    }

    @PostMapping(DEVICE_BULK_CREATE)
    @Permission("DEVICE:CREATE")
    public BulkJobStatusResponse bulkDeviceCreation(@RequestBody BulkDeviceRequest request) {
        return deviceMngService.processBulkDeviceCreation(request);
    }

    @PostMapping(DEVICES_GET_ALL_BY_STORE_ID)
    @Permission("DEVICE:READ")
    public DeviceResponse getAllDevicesByStoreId(@RequestBody @Validated GetStoreAssociatedDevicesRequest request) {
        return deviceMngService.getAllDevicesByStoreId(request);
    }

    @PostMapping(GET_ALL_COUNTS)
    @Permission("DEVICE:READ")
    public DeviceResponse getAllDeviceModelMerchantStoreAndAcquirerCounts(@RequestBody @Validated GetAllCountsAssociatedDeviceRequest request) {
        return deviceMngService.getAllDeviceModelMerchantStoreAndAcquirerCounts(request);
    }

    @PostMapping(DEVICE_BULK_BLOCK_OR_UNBLOCK)
    @Permission("DEVICE:UPDATE")
    public BulkJobStatusResponse blockOrUnBlockBulkDevices(@RequestBody @Valid BulkDeviceBlockRequest request){
        return deviceMngService.processBulkBlockOrUnBlock(request);
    }

    @PostMapping(PUSH_FCM_ACCESS_TOKEN)
    @Permission("DEVICE:UPDATE")
    public DeviceResponse getFcmAccessTokenAndSave(@RequestBody @Valid PushFcmAccessTokenRequest request){
        return deviceMngService.getFcmAccessTokenAndSave(request);
    }

    @PostMapping(BULK_DELETE)
    @Permission("DEVICE:DELETE")
    public BulkJobStatusResponse deleteBulkDevice(@RequestBody @Valid CommonDeviceListRequest request){
        return deviceMngService.processBulkDeviceDeletion(request);
    }

}
