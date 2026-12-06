package com.ina.gtms.controller.merchant;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmerchant.BulkMerchantRequest;
import com.ina.gtms.model.merchant.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.MerchantService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_MERCHANT;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_CREATE;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_DELETE;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_UPDATE;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_GET;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_MERCHANT;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_MERCHANT_WITH_STORES;
import static com.ina.gtms.constants.ApiConstants.MERCHANTS_BULK_CREATE;
import static com.ina.gtms.constants.ApiConstants.MERCHANT_STATUS_UPDATE;
import static com.ina.gtms.constants.ApiConstants.API_PUSH_UPDATE_TO_ALL_MERCHANTS;

@RestController
@RequestMapping(API_ROOT_MERCHANT+"/")
public class MerchantController {

    private final MerchantService merchantService;

    @Autowired
    public MerchantController(MerchantService merchantService) {
        this.merchantService = merchantService;
    }

    @PostMapping(MERCHANT_CREATE)
    @Permission("MERCHANT:CREATE")
    public MerchantResponse create(@RequestBody @Valid MerchantCreateRequest request) {
        return merchantService.addMerchant(request);
    }

    @PostMapping(MERCHANT_DELETE)
    @Permission("MERCHANT:DELETE")
    public MerchantResponse delete(@RequestBody @Valid CommonDeleteRequest request) {
        return merchantService.delete(request);
    }

    @PostMapping(MERCHANT_GET)
    @Permission("MERCHANT:READ")
    public MerchantResponse getMerchant(@RequestBody @Valid MerchantGetRequest request) {
        return merchantService.getMerchant(request);
    }

    @PostMapping(MERCHANT_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public MerchantResponse update(@RequestBody @Valid MerchantUpdateRequest request) {
        return merchantService.updateMerchant(request);
    }

    @PostMapping(GET_ALL_MERCHANT)
    @Permission("MERCHANT:READ")
    public MerchantResponse getAllMerchants(@RequestBody @Valid MerchantGetAllRequest request) {
        return merchantService.getAllMerchants(request);
    }

    @PostMapping({GET_ALL_MERCHANT_WITH_STORES, "getAllMerchantWithStores"})
    @Permission("MERCHANT:READ")
    public MerchantResponse getAllMerchantWithStores(@RequestBody @Valid GetAllMerchantWithStoresRequest request) {
        return merchantService.getAllMerchantWithStores(request);
    }

    @PostMapping(MERCHANTS_BULK_CREATE)
    @Permission("MERCHANT:CREATE")
    public BulkJobStatusResponse bulkMerchantCreation(@RequestBody BulkMerchantRequest request) {
        return merchantService.processBulkMerchantCreation(request);
    }

    @PostMapping(MERCHANT_STATUS_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public MerchantResponse updateMerchantStatusActiveOrInActive(@RequestBody @Valid UpdateMerchantStatusRequest request) {
        return merchantService.updateMerchantStatusActiveOrInActive(request);
    }

    @PostMapping(API_PUSH_UPDATE_TO_ALL_MERCHANTS)
    @Permission("MERCHANT:UPDATE")
    public MerchantResponse pushUpdateToAllMerchants(@RequestBody @Valid PushUpdateToAllMerchantsRequest request) {
        return merchantService.pushUpdateToAllMerchants(request);
    }

}
