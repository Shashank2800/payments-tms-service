package com.ina.gtms.service;

import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiInContext;
import com.ina.common.model.GTMSCommonRequest;
import com.ina.common.response.message.InaPayMessages;
import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import java.util.concurrent.Executor;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ModelDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.bulkupdates.BulkDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelInfo;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelRequest;
import com.ina.gtms.model.model.*;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ModelDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

import static com.ina.gtms.constants.GTMSCommonTestUtils.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ModelMngServiceTest {

    @Mock
    private InaPayMessages inaPayMessages;

    @Mock
    ModelDetailsRepository modelDetailsRepository;

    @Mock
    MerchantDetailsRepository merchantDetailsRepository;

    @Mock
    StoreDetailsRepository storeDetailsRepository;

    @Mock
    DeviceDetailsRepository deviceDetailsRepository;

    @Mock
    DeviceMngService deviceMngService;

    @InjectMocks
    private ModelMngService modelMngService;

    @Mock
    SecurityContext securityContext;

    @Mock
    Authentication authentication;

    @Mock
    AuditDetailsRepository auditDetailsRepository;

    @Mock
    Jwt jwt;

    @Mock
    AmazonS3Service amazonS3Service;

    @Mock
    BulkJobService bulkJobService;

    @Mock
    Executor bulkExecutor;

    private final String jobId = UUID.randomUUID().toString();

    public final MultipartFile multipartFile = getListOfFiles().getFirst();

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        prepareMockJwt();
    }

    @Test
    void testCreateModelApi() throws IOException {
        prepareMockJwt();
        ModelCreateRequest request = new ModelCreateRequest();
        request.setApiInContext(createApiInContext());
        request.setModelInfo(createModelInfo());
        when(modelDetailsRepository.save(any(ModelDetails.class))).thenReturn(createModelDetails());
        when(auditDetailsRepository.save(any()))
                .thenReturn(AuditDetails.builder().id(UUID.randomUUID()).eventSubType(EventSubType.CREATE).createdBy("me").build());
        ModelResponse response = modelMngService.createModel(request, multipartFile);
        assertNotNull(response);
        Assertions.assertEquals(request.getApiInContext().getInputRefId(),
                response.getApiOutContext().getOutputRefId());
        verify(modelDetailsRepository, times(1)).save(any(ModelDetails.class));
    }

    @Test
    void testDuplicateModel() {
        ModelCreateRequest request = new ModelCreateRequest();
        request.setApiInContext(createApiInContext());
        request.setModelInfo(createModelInfo());
        when(modelDetailsRepository.existsByNameAndIsDeleted(request.getModelInfo().getName(), false)).thenReturn(true);
        CommonValidationException thrown = Assertions.assertThrows(CommonValidationException.class,
                () -> modelMngService.createModel(request, multipartFile)
        );
        assertEquals(DUPLICATE_MODEL, thrown.getCode(), DUPLICATE_MODEL);
    }

    @Test
    void testUpdateModel() throws IOException {
        prepareMockJwt();
        ModelRequest request = getModelRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(createModelDetails()));

        when(modelDetailsRepository.save(any(ModelDetails.class))).thenReturn(createModelDetails());
        ModelResponse response = modelMngService.updateModel(request, multipartFile);
        assertNotNull(response);
    }

    @Test
    void testUpdateModelNotFound() {
        ModelRequest request = getModelRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.empty());

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.updateModel(request, multipartFile)
        );
        assertEquals(INVALID_MODEL_ID, exception.getCode(), INVALID_MODEL_ID);
    }

    @Test
    void testUpdateModelThrowsDuplicateModelName() {
        ModelRequest request = getModelRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(createModelDetails()));
        when(modelDetailsRepository.existsByNameAndIsDeleted(anyString(),anyBoolean())).thenReturn(true);
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.updateModel(request, multipartFile)
        );
        assertEquals(DUPLICATE_MODEL_NAME, exception.getCode(), DUPLICATE_MODEL_NAME);
    }

    @Test
    void testGetModel() {
        assertNotNull(modelMngService);
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(createModelDetails()));

        ModelResponse response = modelMngService.getModel(request);
        assertNotNull(response);
        Assertions.assertEquals(request.getApiInContext().getInputRefId(),
                response.getApiOutContext().getOutputRefId());

        assertNotNull(response.getOutputData());
        verify(modelDetailsRepository, times(1)).findByIdAndIsDeleted(any(UUID.class),
                any(Boolean.class));
    }

    @Test
    void testGetModelNotFound() {
        assertNotNull(modelMngService);
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.empty());

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.getModel(request)
        );
        assertEquals(INVALID_MODEL_ID, exception.getCode(), INVALID_MODEL_ID);
    }

    @Test
    void testDelete() {
        prepareMockJwt();
        CommonDeleteRequest request = getCommonDeleteRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(createModelDetails()));
        when(deviceDetailsRepository.findByModelId(any())).thenReturn(List.of());
        when(modelDetailsRepository.save(any())).thenReturn(createModelDetails());
        when(auditDetailsRepository.save(any())).thenReturn(AuditDetails.builder().build());
        ModelResponse response = modelMngService.delete(request);
        assertNotNull(response);
        Assertions.assertEquals(request.getApiInContext().getInputRefId(),
                response.getApiOutContext().getOutputRefId());
    }

    @Test
    void testDeleteModelCannotDelete() {
        CommonDeleteRequest request = getCommonDeleteRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(createModelDetails()));
        when(deviceDetailsRepository.findByModelId(any())).thenReturn(List.of(createDeviceDetails()));
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.delete(request)
        );
        Assertions.assertEquals(MODEL_CAN_NOT_DELETED, exception.getCode(), MODEL_CAN_NOT_DELETED);
    }

    @Test
    void testDeleteNotFound() {
        CommonDeleteRequest request = getCommonDeleteRequest();
        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.empty());
        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.delete(request)
        );
        Assertions.assertEquals(INVALID_MODEL_ID, exception.getCode(), INVALID_MODEL_ID);

        verify(modelDetailsRepository, never()).save(any(ModelDetails.class));
    }

    @Test
    void testGetAllModels() {
        assertNotNull(modelMngService);
        ModelGetAllRequest request = new ModelGetAllRequest();
        request.setApiInContext(createApiInContext());
        when(modelDetailsRepository.findAllByIsDeletedFalse()).thenReturn(Optional.of(List.of(createModelDetails())));
        ModelResponse response = modelMngService.findAllModels(request);
        assertNotNull(response);
        Assertions.assertEquals(request.getApiInContext().getInputRefId(),
                response.getApiOutContext().getOutputRefId());
    }

    @Test
    void getAllModelsAssociatedWithMerchantReturnsValidResponse() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        DeviceDetails device1 = new DeviceDetails();
        device1.setModelName("ModelA");
        device1.setIsDeleted(false);

        DeviceDetails device2 = new DeviceDetails();
        device2.setModelName("ModelB");
        device2.setIsDeleted(false);

        DeviceDetails device3 = new DeviceDetails();
        device3.setModelName("ModelA");
        device3.setIsDeleted(false);

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));

        when(deviceDetailsRepository.findAllByMerchantId(gtmsCommonRequest.getId()))
                .thenReturn(Optional.of(List.of(device1, device2, device3)));

        ModelResponse response = modelMngService.getAllModelsAssociatedWithMerchant(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void getAllModelsAssociatedWithMerchantReturnsEmptyResponseWhenNoDevices() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean())).thenReturn(Optional.of(mock(StoreDetails.class)));

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.getAllModelsAssociatedWithStoreId(request)
        );
        assertEquals(STORE_ASSOCIATED_MODELS_NOT_FOUND, exception.getCode(), STORE_ASSOCIATED_MODELS_NOT_FOUND);
    }

    @Test
    void getAllModelsAssociatedWithMerchantFiltersDeletedDevices() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        DeviceDetails device1 = new DeviceDetails();
        device1.setModelName("ModelA");
        device1.setIsDeleted(false);

        DeviceDetails device2 = new DeviceDetails();
        device2.setModelName("ModelB");
        device2.setIsDeleted(true);

        when(merchantDetailsRepository.findByIdAndIsDeleted(any(),anyBoolean())).thenReturn(Optional.of(mock(MerchantDetails.class)));

        when(deviceDetailsRepository.findAllByMerchantId(gtmsCommonRequest.getId()))
                .thenReturn(Optional.of(List.of(device1, device2)));
        ModelResponse response = modelMngService.getAllModelsAssociatedWithMerchant(request);
        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void getAllModelsAssociatedWithStoreIdReturnsValidResponse() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        DeviceDetails device1 = new DeviceDetails();
        device1.setModelId(UUID.randomUUID());
        device1.setIsDeleted(false);

        DeviceDetails device2 = new DeviceDetails();
        device2.setModelId(UUID.randomUUID());
        device2.setIsDeleted(false);

        ModelDetails model1 = new ModelDetails();
        model1.setName("ModelA");

        ModelDetails model2 = new ModelDetails();
        model2.setName("ModelB");

        when(deviceDetailsRepository.findAllByStoreId(gtmsCommonRequest.getId()))
                .thenReturn(Optional.of(List.of(device1, device2)));
        when(modelDetailsRepository.findByIdAndIsDeleted(device1.getModelId(), false))
                .thenReturn(Optional.of(model1));
        when(modelDetailsRepository.findByIdAndIsDeleted(device2.getModelId(), false))
                .thenReturn(Optional.of(model2));
        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(mock(StoreDetails.class)));

        ModelResponse response = modelMngService.getAllModelsAssociatedWithStoreId(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void getAllModelsAssociatedWithStoreIdReturnsEmptyResponseWhenNoDevices() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(mock(StoreDetails.class)));
        when(deviceDetailsRepository.findAllByStoreId(gtmsCommonRequest.getId()))
                .thenReturn(Optional.empty());

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.getAllModelsAssociatedWithStoreId(request)
        );
        assertEquals(STORE_ASSOCIATED_MODELS_NOT_FOUND, exception.getCode(), STORE_ASSOCIATED_MODELS_NOT_FOUND);
    }

    @Test
    void getAllModelsAssociatedWithStoreIdFiltersDeletedDevices() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        DeviceDetails device1 = new DeviceDetails();
        device1.setModelId(UUID.randomUUID());
        device1.setIsDeleted(false);

        DeviceDetails device2 = new DeviceDetails();
        device2.setModelId(UUID.randomUUID());
        device2.setIsDeleted(true);

        ModelDetails model1 = new ModelDetails();
        model1.setName("ModelA");

        when(storeDetailsRepository.findByIdAndIsDeleted(any(), anyBoolean()))
                .thenReturn(Optional.of(mock(StoreDetails.class)));
        when(deviceDetailsRepository.findAllByStoreId(gtmsCommonRequest.getId()))
                .thenReturn(Optional.of(List.of(device1, device2)));
        when(modelDetailsRepository.findByIdAndIsDeleted(device1.getModelId(), false))
                .thenReturn(Optional.of(model1));

        ModelResponse response = modelMngService.getAllModelsAssociatedWithStoreId(request);

        assertNotNull(response);
        assertNotNull(response.getOutputData());
    }

    @Test
    void getAllModelsAssociatedWithStoreIdThrowsExceptionWhenStoreIdInvalid() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        GTMSCommonRequest gtmsCommonRequest = new GTMSCommonRequest();
        gtmsCommonRequest.setId(UUID.randomUUID());
        request.setGtmsCommonRequest(gtmsCommonRequest);

        CommonValidationException exception = assertThrows(CommonValidationException.class,
                () -> modelMngService.getAllModelsAssociatedWithStoreId(request)
        );

        assertEquals(INVALID_STORE_ID, exception.getCode());
    }

    @Test
    void bulkModelCreationProcessesUniqueModelsSuccessfully() {
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());
        prepareMockJwt();
        request.setBulkModelInfoList(
                getBulkModelInfoList()
        );
        when(modelDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        when(modelDetailsRepository.existsByNameAndIsDeleted(anyString(), anyBoolean())).thenReturn(false);
        ModelDetails modelDetails = createModelDetails();
        modelDetails.setName("Model-test");
        modelDetails.setOem("test-oem");
        when(modelDetailsRepository.saveAll(anyList())).thenReturn(List.of(createModelDetails(), modelDetails));

        modelMngService.bulkModelCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void bulkModelCreationHandlesDuplicateModelsInRequest() {
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());
        mockSecurity();
        request.setBulkModelInfoList(getBulkModelInfoList());
        modelMngService.bulkModelCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void bulkModelCreationHandlesModelsAlreadyInDatabase() {
        prepareMockJwt();
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());
        request.setBulkModelInfoList(getBulkModelInfoList());
        when(modelDetailsRepository.existsByNameAndIsDeleted("ModelA", false)).thenReturn(true);
        when(modelDetailsRepository.existsByNameAndIsDeleted("ModelB", false)).thenReturn(false);
        when(modelDetailsRepository.saveAll(anyList())).thenReturn(List.of(createModelDetails()));

        modelMngService.bulkModelCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void bulkModelCreationHandlesEmptyRequest() {
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());
        request.setBulkModelInfoList(Collections.emptyList());

        modelMngService.bulkModelCreation(jobId, request);
        verify(bulkJobService).markCompleted(anyString(), any());
        verify(modelDetailsRepository, never()).existsByNameAndIsDeleted(anyString(), anyBoolean());
        verify(modelDetailsRepository, never()).saveAll(anyList());
    }

    private static List<BulkModelInfo> getBulkModelInfoList() {
        return List.of(BulkModelInfo
                        .builder()
                        .name("ModelA")
                        .oem("ocmA")
                        .description("testDescription")
                        .rowNo("2")
                        .failedReason("")
                        .build(),
                BulkModelInfo
                        .builder()
                        .name("ModelB")
                        .oem("ocmB")
                        .description("testDescription")
                        .rowNo("1")
                        .failedReason("")
                        .build()
        );
    }

    ApiInContext createApiInContext() {
        ApiInContext apiInContext = new ApiInContext();
        apiInContext.setInputRefId("123456");
        apiInContext.setTimeStamp("2023-10-01T10:00:00");
        return apiInContext;
    }

    ModelInfo createModelInfo() {
        return ModelInfo.builder().oem("oem").name("A99").description("a99 device").build();
    }

    ModelDetails createModelDetails() {
        ModelDetails modelDetails = new ModelDetails();
        modelDetails.setName("A99");
        modelDetails.setIsDeleted(Boolean.TRUE);
        modelDetails.setOem("oem");
        modelDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        modelDetails.setCreatedTs(Timestamp.from(Instant.now()));
        return modelDetails;
    }

    DeviceDetails createDeviceDetails() {
        DeviceDetails deviceDetails = new DeviceDetails();
        deviceDetails.setIsDeleted(Boolean.FALSE);
        deviceDetails.setModelName("A99");
        deviceDetails.setStoreName("storeName");
        deviceDetails.setMerchantName("reliance");
        deviceDetails.setStoreName("madhapur");
        return deviceDetails;
    }

    void mockSecurity() {
        SecurityContextHolder.setContext(securityContext);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getClaims()).thenReturn(Map.of("preferred_username", "test-user"));
    }

    @Test
    void testProcessBulkModelCreation() {
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());
        request.setBulkModelInfoList(getBulkModelInfoList());

        BulkJobStatus mockStatus = BulkJobStatus.builder()
                .jobId("test-model-job")
                .total(2)
                .status("IN_PROGRESS")
                .build();
        when(bulkJobService.createJob(BulkJobType.MODEL, 2)).thenReturn(mockStatus);
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any())).thenReturn(new BulkJobStatusResponse());

        BulkJobStatusResponse response = modelMngService.processBulkModelCreation(request);
        assertNotNull(response);
    }

    @Test
    void testBulkModelCreationWithDuplicatesAndDbExceptionAndBatchException() {
        BulkModelRequest request = new BulkModelRequest();
        request.setApiInContext(createApiInContext());

        BulkModelInfo info1 = BulkModelInfo.builder().rowNo("1").name("M1").oem("OEM1").description("desc").build();
        BulkModelInfo info2Duplicate = BulkModelInfo.builder().rowNo("1").name("M1").oem("OEM1").description("desc").build();
        BulkModelInfo info3DbEx = BulkModelInfo.builder().rowNo("3").name("M3").oem("OEM3").description("desc").build();
        BulkModelInfo info4Batch = BulkModelInfo.builder().rowNo("4").name("M4").oem("OEM4").description("desc").build();

        request.setBulkModelInfoList(List.of(info1, info2Duplicate, info3DbEx, info4Batch));

        when(modelDetailsRepository.existsByNameAndIsDeleted("M1", false)).thenReturn(false);
        when(modelDetailsRepository.existsByNameAndIsDeleted("M3", false)).thenThrow(new RuntimeException("DB error"));
        when(modelDetailsRepository.existsByNameAndIsDeleted("M4", false)).thenReturn(false);

        when(modelDetailsRepository.saveAll(anyList())).thenThrow(new RuntimeException("Batch insert failed"));

        modelMngService.bulkModelCreation("job-fail-batch", request);
        verify(bulkJobService).markCompleted(anyString(), any());
    }

    @Test
    void testCreateModelInvalidContentType() {
        ModelCreateRequest request = new ModelCreateRequest();
        request.setApiInContext(createApiInContext());
        request.setModelInfo(createModelInfo());
        MultipartFile textFile = mock(MultipartFile.class);
        when(textFile.getOriginalFilename()).thenReturn("test.txt");

        assertThrows(CommonValidationException.class, () -> modelMngService.createModel(request, textFile));
    }

    @Test
    void testUpdateModelWithExistingLogoReplacement() throws IOException {
        prepareMockJwt();
        ModelRequest request = getModelRequest();
        ModelDetails existingDetails = createModelDetails();
        existingDetails.setName(request.getName());
        existingDetails.setModelLogoUrl("https://s3.example.com/old_logo.png");

        when(modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false))
                .thenReturn(Optional.of(existingDetails));
        when(modelDetailsRepository.save(any(ModelDetails.class))).thenReturn(existingDetails);
        when(amazonS3Service.uploadFileAndGetUrl(any(), anyString())).thenReturn("https://s3.example.com/new_logo.png");

        ModelResponse response = modelMngService.updateModel(request, multipartFile);
        assertNotNull(response);
        verify(amazonS3Service).deleteFiles(anyString(), anyList());
        verify(amazonS3Service).uploadFileAndGetUrl(any(), anyString());
    }

    @Test
    void testGetAllModelsAssociatedWithMerchantAsMerchantUser() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        UUID merchantId = UUID.randomUUID();
        GTMSCommonRequest commonReq = new GTMSCommonRequest();
        commonReq.setId(merchantId);
        request.setGtmsCommonRequest(commonReq);
        prepareMockJwtForMerchant(merchantId);

        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));

        DeviceDetails device1 = createDeviceDetails();
        device1.setModelName("Model1");
        DeviceDetails device2 = createDeviceDetails();
        device2.setModelName("Model1");
        when(deviceDetailsRepository.findAllByMerchantId(merchantId)).thenReturn(Optional.of(List.of(device1, device2)));

        ModelResponse response = modelMngService.getAllModelsAssociatedWithMerchant(request);
        assertNotNull(response);
    }

    @Test
    void testGetAllModelsAssociatedWithMerchantEmptyThrowsException() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        UUID merchantId = UUID.randomUUID();
        GTMSCommonRequest commonReq = new GTMSCommonRequest();
        commonReq.setId(merchantId);
        request.setGtmsCommonRequest(commonReq);
        prepareMockJwt();

        MerchantDetails merchantDetails = getMerchantDetails();
        merchantDetails.setId(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchantDetails));
        when(deviceDetailsRepository.findAllByMerchantId(merchantId)).thenReturn(Optional.of(Collections.emptyList()));

        assertThrows(CommonValidationException.class, () -> modelMngService.getAllModelsAssociatedWithMerchant(request));
    }

    @Test
    void testGetAllModelsAssociatedWithStoreIdAsMerchantUser() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        UUID storeId = UUID.randomUUID();
        UUID merchantId = UUID.randomUUID();
        GTMSCommonRequest commonReq = new GTMSCommonRequest();
        commonReq.setId(storeId);
        request.setGtmsCommonRequest(commonReq);
        prepareMockJwtForMerchant(merchantId);

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(merchantId);
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));

        MerchantDetails merchant = getMerchantDetails();
        merchant.setId(merchantId);
        when(merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)).thenReturn(Optional.of(merchant));

        UUID modelId = UUID.randomUUID();
        DeviceDetails device = createDeviceDetails();
        device.setModelId(modelId);
        when(deviceDetailsRepository.findAllByStoreId(storeId)).thenReturn(Optional.of(List.of(device)));

        ModelDetails modelDetails = createModelDetails();
        modelDetails.setName("A99");
        when(modelDetailsRepository.findByIdAndIsDeleted(modelId, false)).thenReturn(Optional.of(modelDetails));

        ModelResponse response = modelMngService.getAllModelsAssociatedWithStoreId(request);
        assertNotNull(response);
    }

    @Test
    void testGetAllModelsAssociatedWithStoreIdEmptyThrowsException() {
        GetModelRequest request = new GetModelRequest();
        request.setApiInContext(createApiInContext());
        UUID storeId = UUID.randomUUID();
        GTMSCommonRequest commonReq = new GTMSCommonRequest();
        commonReq.setId(storeId);
        request.setGtmsCommonRequest(commonReq);
        prepareMockJwt();

        StoreDetails store = getStoreDetails();
        store.setId(storeId);
        store.setMerchantId(UUID.randomUUID());
        when(storeDetailsRepository.findByIdAndIsDeleted(storeId, false)).thenReturn(Optional.of(store));
        when(deviceDetailsRepository.findAllByStoreId(storeId)).thenReturn(Optional.of(Collections.emptyList()));

        assertThrows(CommonValidationException.class, () -> modelMngService.getAllModelsAssociatedWithStoreId(request));
    }

    @Test
    void testProcessBulkModelDeletion() {
        BulkDeleteRequest bulkModelRequest = new BulkDeleteRequest();
        bulkModelRequest.setApiInContext(getApiInContext());
        bulkModelRequest.setBulkIdsInfoList(getBulkIdsInfo());
        when(modelDetailsRepository.findByIdAndIsDeletedFalse(any()))
                .thenReturn(Optional.of(getModelDetails()));
        when(deviceDetailsRepository.findByModelId(any())).thenReturn(List.of());
        ModelResponse modelResponse = modelMngService.processBulkModelDeletion(bulkModelRequest);
        assertNotNull(modelResponse);
    }

    @Test
    void testModelEligibilityDeleteS3BulkCatchAndDeletionBranches() throws IOException {
        lenient().when(inaPayMessages.get(any())).thenReturn("msg");
        UUID mid = UUID.randomUUID();
        UUID merchId = UUID.randomUUID();

        // 1. MERCHANT role ineligible vs eligible + S3 logo delete + deleted device filter
        ModelDetails model = createModelDetails();
        model.setId(mid);
        model.setCreatedBy("other-user");
        model.setModelLogoUrl("https://s3/logo.png");
        when(modelDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.of(model));

        CommonDeleteRequest delReq = new CommonDeleteRequest();
        delReq.setApiInContext(createApiInContext());
        delReq.setEventType(com.ina.gtms.enums.EventType.MODEL);
        delReq.setEventSubType(EventSubType.DELETE);
        GTMSCommonRequest cr = new GTMSCommonRequest();
        cr.setId(mid);
        delReq.setGtmsCommonRequest(cr);

        try {
            prepareMockJwtForMerchant(merchId);
            CommonValidationException inelig = assertThrows(CommonValidationException.class,
                    () -> modelMngService.delete(delReq));
            assertEquals(MERCHANT_NOT_ELIGIBLE_FOR_MODEL, inelig.getCode());

            model.setCreatedBy(com.ina.gtms.utils.GTMSCommonUtils.getUserName());
            DeviceDetails delDev = createDeviceDetails();
            delDev.setIsDeleted(true);
            when(deviceDetailsRepository.findByModelId(mid)).thenReturn(List.of(delDev));
            assertNotNull(modelMngService.delete(delReq));
            verify(amazonS3Service).deleteFiles(anyString(), eq(List.of("https://s3/logo.png")));
        } finally {
            SecurityContextHolder.clearContext();
        }

        // 2. getAllModelsAssociatedWithMerchant invalid merchant
        prepareMockJwt();
        GetModelRequest gmReq = new GetModelRequest();
        gmReq.setApiInContext(createApiInContext());
        gmReq.setGtmsCommonRequest(cr);
        when(merchantDetailsRepository.findByIdAndIsDeleted(mid, false)).thenReturn(Optional.empty());
        assertEquals(INVALID_MERCHANT_ID, assertThrows(CommonValidationException.class,
                () -> modelMngService.getAllModelsAssociatedWithMerchant(gmReq)).getCode());

        // 3. processBulkModelCreation runs async task, bulkModelCreation outer catch & saveAll audit catch
        BulkModelRequest bulkReq = new BulkModelRequest();
        bulkReq.setApiInContext(createApiInContext());
        BulkModelInfo info = BulkModelInfo.builder()
                .rowNo("10")
                .name("BulkM")
                .oem("oemA")
                .description("desc")
                .failedReason("")
                .build();
        bulkReq.setBulkModelInfoList(List.of(info));
        when(bulkJobService.createJob(eq(BulkJobType.MODEL), anyInt()))
                .thenReturn(BulkJobStatus.builder().jobId("job-m-1").build());
        when(bulkJobService.prepareBulkJobStatusResponse(any(), any(), any()))
                .thenReturn(new BulkJobStatusResponse());
        doAnswer(inv -> { ((Runnable) inv.getArgument(0)).run(); return null; }).when(bulkExecutor).execute(any());
        when(modelDetailsRepository.existsByNameAndIsDeleted("BulkM", false)).thenReturn(false);
        ModelDetails saved = createModelDetails();
        saved.setId(UUID.randomUUID());
        when(modelDetailsRepository.saveAll(anyList())).thenReturn(List.of(saved));
        doThrow(new RuntimeException("audit fail")).when(auditDetailsRepository).saveAll(anyList());
        assertNotNull(modelMngService.processBulkModelCreation(bulkReq));

        BulkModelRequest nullBulk = new BulkModelRequest();
        nullBulk.setApiInContext(createApiInContext());
        modelMngService.bulkModelCreation("job-m-null", nullBulk);
        verify(bulkJobService).markCompleted(eq("job-m-null"), any());

        // 4. processBulkModelDeletion missing model & active device vs invalid UUID
        BulkDeleteRequest bulkDel = new BulkDeleteRequest();
        bulkDel.setApiInContext(createApiInContext());
        UUID missingId = UUID.randomUUID();
        UUID activeDevModelId = UUID.randomUUID();
        bulkDel.setBulkIdsInfoList(List.of(
                new com.ina.gtms.model.schedule.BulkIdsInfo(missingId.toString(), null),
                new com.ina.gtms.model.schedule.BulkIdsInfo(activeDevModelId.toString(), null),
                new com.ina.gtms.model.schedule.BulkIdsInfo("bad-uuid", null)
        ));
        when(modelDetailsRepository.findByIdAndIsDeletedFalse(missingId)).thenReturn(Optional.empty());
        when(modelDetailsRepository.findByIdAndIsDeletedFalse(activeDevModelId)).thenReturn(Optional.of(model));
        DeviceDetails actDev = createDeviceDetails();
        actDev.setIsDeleted(false);
        when(deviceDetailsRepository.findByModelId(missingId)).thenReturn(List.of());
        when(deviceDetailsRepository.findByModelId(activeDevModelId)).thenReturn(List.of(actDev));
        assertNotNull(modelMngService.processBulkModelDeletion(bulkDel));
    }

}
