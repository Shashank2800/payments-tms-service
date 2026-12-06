package com.ina.gtms.controller;

import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.bulkupdates.BulkDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelRequest;
import com.ina.gtms.model.model.*;
import com.ina.gtms.security.authz.annotation.Permission;
import com.ina.gtms.service.ModelMngService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static com.ina.gtms.constants.ApiConstants.API_ROOT_TMS_MODEL;
import static com.ina.gtms.constants.ApiConstants.MODEL_CREATE;
import static com.ina.gtms.constants.ApiConstants.MODEL_DELETE;
import static com.ina.gtms.constants.ApiConstants.MODEL_SELECT;
import static com.ina.gtms.constants.ApiConstants.MODEL_UPDATE;
import static com.ina.gtms.constants.ApiConstants.MODEL_GET_ALL;
import static com.ina.gtms.constants.ApiConstants.MODEL_GET_ALL_ASSOCIATED_WITH_MERCHANT;
import static com.ina.gtms.constants.ApiConstants.MODEL_GET_ALL_ASSOCIATED_WITH_STORE;
import static com.ina.gtms.constants.ApiConstants.MODEL_BULK_CREATE;
import static com.ina.gtms.constants.ApiConstants.MODEL_BULK_DELETE;

@RestController
@RequestMapping(API_ROOT_TMS_MODEL + "/")
public class ModelMngController {

    private final ModelMngService modelMngService;

    @Autowired
    public ModelMngController(ModelMngService modelMngService) {
        this.modelMngService = modelMngService;
    }

    @PostMapping(value = MODEL_CREATE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Permission("MODEL:CREATE")
    public ModelResponse create(@RequestPart("data") @Valid ModelCreateRequest request, @RequestPart(name = "modelLogo") MultipartFile modelLogoFile) throws IOException {
        return modelMngService.createModel(request, modelLogoFile);
    }

    @PostMapping(value = MODEL_UPDATE, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Permission("MODEL:UPDATE")
    public ModelResponse update(@RequestPart("data") @Valid ModelRequest request, @RequestPart(name = "modelLogo", required = false) MultipartFile modelLogoFile) throws IOException {
        return modelMngService.updateModel(request, modelLogoFile);
    }

    @PostMapping(MODEL_DELETE)
    @Permission("MODEL:DELETE")
    public ModelResponse delete(@RequestBody @Valid CommonDeleteRequest request) {
        return modelMngService.delete(request);
    }

    @PostMapping(MODEL_SELECT)
    @Permission("MODEL:READ")
    public ModelResponse select(@RequestBody @Valid GetModelRequest request) {
        return modelMngService.getModel(request);
    }

    @PostMapping(MODEL_GET_ALL)
    @Permission("MODEL:READ")
    public ModelResponse findAllModels(@RequestBody @Valid ModelGetAllRequest modelRequest) {
        return modelMngService.findAllModels(modelRequest);
    }

    @PostMapping(MODEL_GET_ALL_ASSOCIATED_WITH_MERCHANT)
    @Permission("MODEL:READ")
    public ModelResponse getAllModelsAssociatedWithMerchant(@RequestBody @Valid GetModelRequest modelRequest) {
        return modelMngService.getAllModelsAssociatedWithMerchant(modelRequest);
    }

    @PostMapping(MODEL_GET_ALL_ASSOCIATED_WITH_STORE)
    @Permission("MODEL:READ")
    public ModelResponse getAllModelsAssociatedWithStoreId(@RequestBody @Valid GetModelRequest modelRequest) {
        return modelMngService.getAllModelsAssociatedWithStoreId(modelRequest);
    }

    @PostMapping(MODEL_BULK_CREATE)
    @Permission("MODEL:CREATE")
    public BulkJobStatusResponse bulkModelCreation(@RequestBody BulkModelRequest request) {
        return modelMngService.processBulkModelCreation(request);
    }

    @PostMapping(MODEL_BULK_DELETE)
    @Permission("MODEL:DELETE")
    public ModelResponse bulkModelDeletion(@RequestBody BulkDeleteRequest request) {
        return modelMngService.processBulkModelDeletion(request);
    }

}
