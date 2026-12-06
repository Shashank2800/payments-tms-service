package com.ina.gtms.controller;

import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.store.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.StoreMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_STORE;
import static com.ina.gtms.constants.ApiConstants.CREATE_STORE;
import static com.ina.gtms.constants.ApiConstants.STORE_SELECT;
import static com.ina.gtms.constants.ApiConstants.STORE_DELETE;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_STORE;
import static com.ina.gtms.constants.ApiConstants.STORE_UPDATE;
import static com.ina.gtms.constants.ApiConstants.GET_ALL_MERCHANT_ASSOCIATED_STORES;

@RestController
@RequestMapping(value = {API_ROOT_TMS_STORE+"/"})
public class StoreMngController {

    private final StoreMngService storeMngService;

    @Autowired
    public StoreMngController(StoreMngService storeMngService) {
        this.storeMngService = storeMngService;
    }

    @PostMapping(CREATE_STORE)
    @Permission("MERCHANT:CREATE")
    public StoreResponse createStore(@RequestBody @Valid CreateStoreRequest request) {
        return storeMngService.createStore(request);
    }

    @PostMapping(STORE_SELECT)
    @Permission("MERCHANT:READ")
    public StoreResponse getStoreDetailsById(@RequestBody @Valid GetStoreRequest request) {
        return storeMngService.getStoreDetailsById(request);
    }

    @PostMapping(STORE_UPDATE)
    @Permission("MERCHANT:UPDATE")
    public StoreResponse updateStore(@RequestBody @Valid StoreRequest request) {
        return storeMngService.updateStore(request);
    }

    @PostMapping(STORE_DELETE)
    @Permission("MERCHANT:DELETE")
    public StoreResponse deleteStore(@RequestBody @Valid CommonDeleteRequest request) {
        return storeMngService.deleteStore(request);
    }

    @PostMapping(GET_ALL_STORE)
    @Permission("MERCHANT:READ")
    public StoreResponse getAllStores(@RequestBody @Valid GetAllStoreRequest request) {
        return storeMngService.getAllStores(request);
    }

    @PostMapping(GET_ALL_MERCHANT_ASSOCIATED_STORES)
    @Permission("MERCHANT:READ")
    public StoreResponse getAllMerchantAssociatedStores(@RequestBody @Valid GetMerchantAssociatedStoreRequest request) {
        return storeMngService.getAllMerchantAssociatedStores(request);
    }

}
