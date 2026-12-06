package com.ina.gtms.controller;

import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.model.bulkupdates.BulkDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelRequest;
import com.ina.gtms.model.model.*;
import com.ina.gtms.service.ModelMngService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;

import static com.ina.gtms.constants.GTMSCommonTestUtils.getApiInContext;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getListOfFiles;
import static com.ina.gtms.constants.GTMSCommonTestUtils.getCommonDeleteRequest;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ModelMngControllerTest {

    @Mock
    private ModelMngService modelMngService;

    @InjectMocks
    private ModelMngController modelMngController;

    @Test
    void create() throws IOException {
        ModelCreateRequest modelRequest = new ModelCreateRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.createModel(any(), any()))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.create(modelRequest, getListOfFiles().getFirst());
        assertNotNull(modelResponse);
    }

    @Test
    void update() throws IOException {
        ModelRequest modelRequest = new ModelRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.updateModel(any(), any()))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.update(modelRequest, getListOfFiles().getFirst());
        assertNotNull(modelResponse);
    }

    @Test
    void delete() {
        CommonDeleteRequest modelRequest = getCommonDeleteRequest();
        when(modelMngService.delete(modelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.delete(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void select() {
        GetModelRequest modelRequest = new GetModelRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.getModel(modelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.select(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void findAllModels() {
        ModelGetAllRequest modelRequest = new ModelGetAllRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.findAllModels(modelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.findAllModels(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void getAllModelsAssociatedWithMerchant() {
        GetModelRequest modelRequest = new GetModelRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.getAllModelsAssociatedWithMerchant(modelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.getAllModelsAssociatedWithMerchant(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void getAllModelsAssociatedWithStoreId() {
        GetModelRequest modelRequest = new GetModelRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.getAllModelsAssociatedWithStoreId(modelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.getAllModelsAssociatedWithStoreId(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void bulkModelCreation() {
        BulkModelRequest modelRequest = new BulkModelRequest();
        modelRequest.setApiInContext(getApiInContext());
        when(modelMngService.processBulkModelCreation(modelRequest))
                .thenReturn(new BulkJobStatusResponse());
        BulkJobStatusResponse modelResponse = modelMngController.bulkModelCreation(modelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void testBulkModelDeletion() {
        BulkDeleteRequest bulkModelRequest = new BulkDeleteRequest();
        bulkModelRequest.setApiInContext(getApiInContext());
        when(modelMngService.processBulkModelDeletion(bulkModelRequest))
                .thenReturn(new ModelResponse());
        ModelResponse modelResponse = modelMngController.bulkModelDeletion(bulkModelRequest);
        assertNotNull(modelResponse);
    }

}