package com.ina.gtms.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.acquirertnx.*;
import com.ina.gtms.model.bulkupdates.bulktxnacquirer.BulkTxnAcquirerRequest;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.AcquirerTnxMngService;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_TXN_ACQUIRER;
import static com.ina.gtms.constants.ApiConstants.ACQUIRER_TXN_DELETE;
import static com.ina.gtms.constants.ApiConstants.ACQUIRER_TXN_CREATE;
import static com.ina.gtms.constants.ApiConstants.ACQUIRER_TXN_SELECT;
import static com.ina.gtms.constants.ApiConstants.ACQUIRER_TXN_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.ACQUIRER_TXN_UPDATE;
import static com.ina.gtms.constants.ApiConstants.GET_DEVICE_ASSOCIATED_ACQUIRERS;
import static com.ina.gtms.constants.ApiConstants.ACQUIRERS_TXN_BULK_CREATE;

@RestController
@RequestMapping(API_ROOT_TMS_TXN_ACQUIRER + "/")
public class AcquirerTxnController {

    private final AcquirerTnxMngService acquirerTnxMngService;

    @Autowired
    public AcquirerTxnController(AcquirerTnxMngService acquirerTnxMngService) {
        this.acquirerTnxMngService = acquirerTnxMngService;
    }

    @PostMapping(ACQUIRER_TXN_CREATE)
    @Permission("ACQUIRER:CREATE")
    public AcquirerTnxResponse create(@RequestBody @Valid AcquirerTnxCreateRequest request) {
        return acquirerTnxMngService.createAcquirer(request);
    }

    @PostMapping(ACQUIRER_TXN_UPDATE)
    @Permission("ACQUIRER:UPDATE")
    public AcquirerTnxResponse updateAcquirer(@RequestBody @Valid AcquirerTnxRequest request) {
        return acquirerTnxMngService.updateAcquirer(request);
    }

    @PostMapping(ACQUIRER_TXN_DELETE)
    @Permission("ACQUIRER:DELETE")
    public AcquirerTnxResponse delete(@RequestBody @Valid AcquirerTnxDeleteRequest request) {
        return acquirerTnxMngService.deleteAcquirer(request);
    }

    @PostMapping(ACQUIRER_TXN_SELECT)
    @Permission("ACQUIRER:READ")
    public AcquirerTnxResponse getAcquirer(@RequestBody @Valid AcquirerTnxGetRequest request) {
        return acquirerTnxMngService.getAcquirer(request);
    }

    @PostMapping(ACQUIRER_TXN_GET_ALL)
    @Permission("ACQUIRER:READ")
    public AcquirerTnxResponse getAllAcquirers(@RequestBody @Valid AcquirerTnxGetAllRequest request) {
        return acquirerTnxMngService.getAllAcquirers(request);
    }

    @PostMapping(GET_DEVICE_ASSOCIATED_ACQUIRERS)
    @Permission("ACQUIRER:READ")
    public AcquirerTnxResponse getDevicesAssociatedAcquirer(@RequestBody @Valid GetDeviceAssociatedAcquirerTxns request) {
        return acquirerTnxMngService.getDevicesAssociatedAcquirer(request);
    }

    @PostMapping(ACQUIRERS_TXN_BULK_CREATE)
    @Permission("ACQUIRER:CREATE")
    public BulkJobStatusResponse bulkAcquirerCreation(@RequestBody BulkTxnAcquirerRequest request) {
        return acquirerTnxMngService.processBulkAcquirerCreation(request);
    }
}
