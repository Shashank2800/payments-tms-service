package com.ina.gtms.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.common.model.Request;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.maxdevicecountrequest.ApproveOrRejectRequest;
import com.ina.gtms.model.maxdevicecountrequest.CheckWhetherDeviceRequestExistRequest;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountRequestResponse;
import com.ina.gtms.model.maxdevicecountrequest.MaxDeviceCountUpdateRequest;
import com.ina.gtms.model.maxdevicecountrequest.UpdateStoreMaxDeviceCountRequest;
import com.ina.gtms.model.CommonDeviceListRequest;
import com.ina.gtms.model.maxrkicountrequest.ApproveOrRejectRequestForRki;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountRequestResponse;
import com.ina.gtms.model.maxrkicountrequest.MaxRkiCountUpdateRequest;
import com.ina.gtms.security.authz.annotation.AccessControl;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.MaxDeviceCountRequestService;
import com.ina.gtms.service.MaxRkiCountRequestService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_MAKER_CHECKER;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_DEVICE_COUNT_UPDATE;
import static com.ina.gtms.constants.ApiConstants.APPROVE_OR_REJECT;
import static com.ina.gtms.constants.ApiConstants.FETCH_ALL_PENDING_MAX_DEVICE_COUNT_REQUESTS;
import static com.ina.gtms.constants.ApiConstants.CHECK_WHETHER_DEVICE_REQUEST_EXIST;
import static com.ina.gtms.constants.ApiConstants.FETCH_ALL_MAX_DEVICE_COUNT_REQUESTS;
import static com.ina.gtms.constants.ApiConstants.DELETE_DEVICES_TO_REDUCE_MAX_DEVICE_COUNT;
import static com.ina.gtms.constants.ApiConstants.UPDATE_STORES_TO_REDUCE_MAX_DEVICE_COUNT;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_RKI_COUNT_UPDATE;
import static com.ina.gtms.constants.ApiConstants.APPROVE_OR_REJECT_MAX_RKI_COUNT;
import static com.ina.gtms.constants.ApiConstants.FETCH_ALL_PENDING_MAX_RKI_COUNT_REQUESTS;
import static com.ina.gtms.constants.ApiConstants.FETCH_ALL_MAX_RKI_COUNT_REQUESTS;

@RestController
@RequestMapping(value = { API_MAKER_CHECKER + "/" })
public class MakerCheckerController {

    private final MaxDeviceCountRequestService maxDeviceCountRequestService;

    private final MaxRkiCountRequestService maxRkiCountRequestService;

    @Autowired
    public MakerCheckerController(MaxDeviceCountRequestService maxDeviceCountRequestService,
            MaxRkiCountRequestService maxRkiCountRequestService) {
        this.maxDeviceCountRequestService = maxDeviceCountRequestService;
        this.maxRkiCountRequestService = maxRkiCountRequestService;
    }

    @PostMapping(MERCHANT_DEVICE_COUNT_UPDATE)
    @Permission("DEVICE_LIMIT_REQUEST:UPDATE")
    public MaxDeviceCountRequestResponse maxDeviceCountUpdate(@RequestBody @Valid MaxDeviceCountUpdateRequest request) {
        return maxDeviceCountRequestService.maxDeviceCountUpdate(request);
    }

    @PostMapping(DELETE_DEVICES_TO_REDUCE_MAX_DEVICE_COUNT)
    @Permission("DEVICE_LIMIT_REQUEST:UPDATE")
    public BulkJobStatusResponse deleteDevicesToReduceMaxDeviceCount(
            @RequestBody @Valid CommonDeviceListRequest request) {
        return maxDeviceCountRequestService.processBulkDeleteDevicesToReduceMaxDeviceCount(request);
    }

    @PostMapping(UPDATE_STORES_TO_REDUCE_MAX_DEVICE_COUNT)
    @Permission("DEVICE_LIMIT_REQUEST:UPDATE")
    public BulkJobStatusResponse updateStoresToReduceMaxDeviceCount(
            @RequestBody @Valid UpdateStoreMaxDeviceCountRequest request) {
        return maxDeviceCountRequestService.processBulkUpdateStoresToReduceMaxDeviceCount(request);
    }

    @PostMapping(FETCH_ALL_MAX_DEVICE_COUNT_REQUESTS)
    @Permission("DEVICE_LIMIT_REQUEST:READ")
    public MaxDeviceCountRequestResponse fetchAllMaxDeviceCountRequests(@RequestBody @Valid PaginationRequest request) {
        return maxDeviceCountRequestService.fetchAllMaxDeviceCountRequests(request);
    }

    @PostMapping(FETCH_ALL_PENDING_MAX_DEVICE_COUNT_REQUESTS)
    @Permission("DEVICE_LIMIT_REQUEST:READ")
    public MaxDeviceCountRequestResponse fetchAllPendingMaxDeviceCountRequests(@RequestBody @Valid Request request) {
        return maxDeviceCountRequestService.fetchAllPendingMaxDeviceCountRequests(request);
    }

    @PostMapping(CHECK_WHETHER_DEVICE_REQUEST_EXIST)
    public MaxDeviceCountRequestResponse checkWhetherDeviceRequestExist(
            @RequestBody @Valid CheckWhetherDeviceRequestExistRequest request) {
        return maxDeviceCountRequestService.checkWhetherDeviceRequestExist(request);
    }

    @PostMapping(APPROVE_OR_REJECT)
    @AccessControl(roles = { "MERCHANT", "ADMIN" }, permission = "DEVICE_LIMIT_REQUEST:UPDATE")
    public MaxDeviceCountRequestResponse approveOrRejectMaxDeviceCountRequest(
            @RequestBody @Valid ApproveOrRejectRequest request) {
        return maxDeviceCountRequestService.approveOrRejectMaxDeviceCountRequest(request);
    }

    @PostMapping(MERCHANT_RKI_COUNT_UPDATE)
    @Permission("RKI_LIMIT_REQUEST:UPDATE")
    public MaxRkiCountRequestResponse maxRkiCountUpdate(@RequestBody @Valid MaxRkiCountUpdateRequest request) {
        return maxRkiCountRequestService.maxRkiCountUpdate(request);
    }

    @PostMapping(FETCH_ALL_MAX_RKI_COUNT_REQUESTS)
    @Permission("RKI_LIMIT_REQUEST:READ")
    public MaxRkiCountRequestResponse fetchAllMaxRkiCountRequests(@RequestBody @Valid PaginationRequest request) {
        return maxRkiCountRequestService.fetchAllMaxRkiCountRequests(request);
    }

    @PostMapping(FETCH_ALL_PENDING_MAX_RKI_COUNT_REQUESTS)
    @Permission("RKI_LIMIT_REQUEST:READ")
    public MaxRkiCountRequestResponse fetchAllPendingMaxRkiCountRequests(@RequestBody @Valid Request request) {
        return maxRkiCountRequestService.fetchAllPendingMaxRkiCountRequests(request);
    }

    @PostMapping(APPROVE_OR_REJECT_MAX_RKI_COUNT)
    @AccessControl(roles = { "ADMIN" }, permission = "RKI_LIMIT_REQUEST:UPDATE")
    public MaxRkiCountRequestResponse approveOrRejectMaxRkiCountRequest(
            @RequestBody @Valid ApproveOrRejectRequestForRki request) {
        return maxRkiCountRequestService.approveOrRejectMaxRkiCountRequest(request);
    }

}
