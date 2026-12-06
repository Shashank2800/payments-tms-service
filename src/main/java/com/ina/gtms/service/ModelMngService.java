package com.ina.gtms.service;

import com.ina.gtms.aws.service.AmazonS3Service;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.model.BulkJobStatusResponse;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ModelDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.EventSubType;
import com.ina.gtms.enums.EventType;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.bulkupdates.BulkDeleteRequest;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelInfo;
import com.ina.gtms.model.bulkupdates.bulkmodel.BulkModelRequest;
import com.ina.gtms.model.model.*;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.ModelDetailsRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.utils.CommonOverview;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import static com.ina.gtms.constants.ApiConstants.LOGO;
import static com.ina.gtms.constants.ApiConstants.MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DUPLICATE_MODEL;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MODEL_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_STORE_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_ASSOCIATED_MODELS_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_ASSOCIATED_MODELS_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MODEL_CAN_NOT_DELETED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DUPLICATE_MODEL_NAME;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.FILE_CONTENT_TYPE_NOT_ALLOWED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_NOT_ELIGIBLE_FOR_MODEL;
import static com.ina.gtms.utils.GTMSCommonUtils.*;

@Slf4j
@Service
public class ModelMngService extends CommonValidator<ModelRequest> {

    private final ModelDetailsRepository modelDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final AmazonS3Service amazonS3Service;

    private final BulkJobService bulkJobService;

    @Qualifier("bulkExecutor")
    private final Executor bulkExecutor;

    @Autowired
    protected ModelMngService(InaPayMessages messages, ModelDetailsRepository repository, MerchantDetailsRepository merchantDetailsRepository, StoreDetailsRepository storeDetailsRepository, DeviceDetailsRepository deviceDetailsRepository, AuditDetailsRepository auditDetailsRepository, AmazonS3Service amazonS3Service, BulkJobService bulkJobService, Executor bulkExecutor) {
        super(messages);
        this.modelDetailsRepository = repository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.amazonS3Service = amazonS3Service;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public ModelResponse createModel(ModelCreateRequest request, MultipartFile modelLogoFile) throws IOException {

        log.info("--> Inside ModelMngService createModel()");
        evaluate(request.getApiInContext());
        ModelInfo modelInfo = request.getModelInfo();

        boolean exists = modelDetailsRepository.existsByNameAndIsDeleted(modelInfo.getName(), false);
        if(exists)
                throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DUPLICATE_MODEL, messages.get(DUPLICATE_MODEL), new Throwable());

        ModelDetails model = GTMSCommonUtils.copyProperties(ModelDetails.class, modelInfo);
        String contentType = Files.probeContentType(Paths.get(Objects.requireNonNull(modelLogoFile.getOriginalFilename())));
        if (!List.of("image/jpeg", "image/png").contains(contentType)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    FILE_CONTENT_TYPE_NOT_ALLOWED, messages.get(FILE_CONTENT_TYPE_NOT_ALLOWED), new Throwable());
        }
        model.setModelLogoUrl(amazonS3Service.uploadFileAndGetUrl(modelLogoFile, request.getModelInfo().getName() + LOGO));
        model.setCreatedBy(GTMSCommonUtils.getUserName());
        model.setIsDeleted(false);
        model.setUpdatedBy(GTMSCommonUtils.getUserName());
        model.setCreatedTs(Timestamp.from(Instant.now()));
        model.setUpdatedTs(Timestamp.from(Instant.now()));
        ModelDetails details = modelDetailsRepository.save(model);
        String modelMessage = "Model Details added successfully";
        String auditMessage = "Model Created successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(model);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, model.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- ModelMngService createModel()");
        return prepareModelResponse(details, request.getApiInContext().getInputRefId(), modelMessage);
    }

    private ModelResponse prepareModelResponse(Object details, String inputRefId, String modelMessage) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(modelMessage);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ModelResponse modelResponse = new ModelResponse();
        modelResponse.setApiOutContext(apiOutContext);
        modelResponse.setOutputData(details);
        return modelResponse;
    }

    public ModelResponse updateModel(ModelRequest request, MultipartFile modelLogoFile) throws IOException {

        log.info("--> Inside ModelMngService updateModel()");
        evaluate(request);
        UUID modelId = request.getGtmsCommonRequest().getId();

        ModelDetails modelDetails = modelDetailsRepository.findByIdAndIsDeleted(modelId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MODEL_ID, messages.get(INVALID_MODEL_ID), new Throwable()));

        if(!modelDetails.getName().equals(request.getName()) && modelDetailsRepository.existsByNameAndIsDeleted(request.getName(), false))
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    DUPLICATE_MODEL_NAME, messages.get(DUPLICATE_MODEL_NAME), new Throwable());
        checkUserIsEligible(modelDetails, request.getApiInContext().getInputRefId());
        ModelDetails cloneModelDetails = GTMSCommonUtils.copyProperties(ModelDetails.class, modelDetails);
        if(modelLogoFile != null ){
            if(modelDetails.getModelLogoUrl() != null) {
                amazonS3Service.deleteFiles(modelDetails.getName() + LOGO, List.of(modelDetails.getModelLogoUrl()));
            }
            modelDetails.setModelLogoUrl(amazonS3Service.uploadFileAndGetUrl(modelLogoFile, request.getName() + LOGO));
        }
        modelDetails.setDescription(request.getDescription());
        modelDetails.setName(request.getName());
        modelDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        modelDetails.setUpdatedTs(Timestamp.from(Instant.now()));

        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneModelDetails, modelDetails);
        ModelDetails details = modelDetailsRepository.save(modelDetails);
        String modelMessage = "Model Details updated successfully";
        String auditMessage = "Model updated successfully";
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, details.getId(),request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- ModelMngService updateModel()");
        return prepareModelResponse(details, request.getApiInContext().getInputRefId(), modelMessage);
    }

    private void checkUserIsEligible(ModelDetails modelDetails, String inputRefId) {
        if(GTMSCommonUtils.getUserRoles().contains(MERCHANT) && !GTMSCommonUtils.getUserName().equals(modelDetails.getCreatedBy())){
            throw new CommonValidationException(inputRefId, MERCHANT_NOT_ELIGIBLE_FOR_MODEL,
                    messages.get(MERCHANT_NOT_ELIGIBLE_FOR_MODEL), new Throwable());
        }
    }

    public ModelResponse getModel(GetModelRequest request) {
        log.info("--> Inside ModelMngService getModel()");
        evaluate(request.getApiInContext());
        ModelDetails modelDetails = modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MODEL_ID, messages.get(INVALID_MODEL_ID), new Throwable()));

        log.info("<-- ModelMngService getModel()");

        return prepareModelResponse(modelDetails, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }


    public ModelResponse delete(CommonDeleteRequest request) {
        log.info("--> Inside ModelMngService delete()");
        evaluate(request.getApiInContext());
        ModelDetails modelDetails = modelDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MODEL_ID, messages.get(INVALID_MODEL_ID), new Throwable()
                ));
        checkUserIsEligible(modelDetails, request.getApiInContext().getInputRefId());
        ModelDetails persistedModelDetails = GTMSCommonUtils.copyProperties(ModelDetails.class, modelDetails);

        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findByModelId(request.getGtmsCommonRequest().getId())
                .stream()
                .filter(details -> !details.getIsDeleted())
                .toList();

        if(!deviceDetailsList.isEmpty())
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MODEL_CAN_NOT_DELETED, messages.get(MODEL_CAN_NOT_DELETED), new Throwable());
        if(StringUtils.isNotBlank(modelDetails.getModelLogoUrl())){
            amazonS3Service.deleteFiles(modelDetails.getName() + LOGO, List.of(modelDetails.getModelLogoUrl()));
        }

        modelDetails.setIsDeleted(Boolean.TRUE);
        modelDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
        modelDetails.setUpdatedTs(Timestamp.from(Instant.now()));
        Changeset changeSet = GTMSCommonUtils.getChangeSet(persistedModelDetails, modelDetails);
        modelDetailsRepository.save(modelDetails);
        String modelMessage = "Model Information (" + modelDetails.getId() + ") deleted successfully";
        String auditMessage = "Model deleted successfully";
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, modelDetails.getId(), EventType.MODEL, EventSubType.DELETE, auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- ModelMngService delete()");
        return prepareModelResponse(null, request.getApiInContext().getInputRefId(), modelMessage);
    }

    public ModelResponse findAllModels(ModelGetAllRequest request) {
        log.info("--> ModelMngService findAllModels()");
        evaluate(request.getApiInContext());
        List<ModelDetails> sortedModelList = modelDetailsRepository.findAllByIsDeletedFalse()
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(ModelDetails::getUpdatedTs))
                .toList()
                .reversed();

        log.info("<-- ModelMngService findAllModels()");
        return prepareModelResponse(sortedModelList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

        public ModelResponse getAllModelsAssociatedWithMerchant(GetModelRequest request) {
        log.info("--> ModelMngService getAllModelsAssociatedWithMerchant()");
        evaluate(request.getApiInContext());

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(), false)
                .orElseThrow( ()-> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(merchantDetails.getId(), request.getApiInContext(), merchantDetailsRepository, messages);
        List<CommonOverview> commonOverviewList = deviceDetailsRepository.findAllByMerchantId(request.getGtmsCommonRequest().getId())
                .orElse(Collections.emptyList())
                .stream()
                .filter(details -> !details.getIsDeleted())
                .collect(Collectors.groupingBy(DeviceDetails::getModelName, Collectors.counting()))
                .entrySet()
                .stream()
                .map(entry -> new CommonOverview(entry.getKey(), entry.getValue()))
                .toList();
        if(commonOverviewList.isEmpty()){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_MODELS_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_MODELS_NOT_FOUND), new Throwable());
        }
        log.info("<-- ModelMngService getAllModelsAssociatedWithMerchant()");
        return prepareModelResponse(commonOverviewList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ModelResponse getAllModelsAssociatedWithStoreId(GetModelRequest request) {
        log.info("--> ModelMngService getAllModelsAssociatedWithStoreId()");
        evaluate(request.getApiInContext());
        UUID storeId = request.getGtmsCommonRequest().getId();

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow( ()-> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findAllByStoreId(storeId)
                .orElse(Collections.emptyList());

        List<CommonOverview> filteredCommonOverviewList = deviceDetailsList
                .stream()
                .filter(deviceDetails -> !deviceDetails.getIsDeleted())
                .flatMap(details ->
                        modelDetailsRepository.findByIdAndIsDeleted(details.getModelId(), false)
                                .stream()
                ).toList()
                .stream()
                .collect(Collectors.groupingBy(ModelDetails::getName, Collectors.counting()))
                .entrySet()
                .stream()
                .map(entry -> new CommonOverview(entry.getKey(), entry.getValue()))
                .toList();

        if ((filteredCommonOverviewList.isEmpty())){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_MODELS_NOT_FOUND, messages.get(STORE_ASSOCIATED_MODELS_NOT_FOUND), new Throwable());
        }

        log.info("<-- ModelMngService getAllModelsAssociatedWithStoreId()");
        return prepareModelResponse(filteredCommonOverviewList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public BulkJobStatusResponse processBulkModelCreation(BulkModelRequest request){
        BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.MODEL, request.getBulkModelInfoList().size());
        CompletableFuture.runAsync(
                () -> bulkModelCreation(bulkJobStatus.getJobId(), request),
                new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext())
        );
        return bulkJobService.prepareBulkJobStatusResponse(bulkJobStatus, request.getApiInContext().getInputRefId(), "bulk model creation job created.");
    }

    public void bulkModelCreation(String jobId, BulkModelRequest request) {
        log.info("--> ModelMngService bulkModelCreation() for jobId: {}", jobId);
        List<ModelDetails> models = new ArrayList<>();
        List<BulkModelInfo> failedList = new ArrayList<>();

        try {
            evaluate(request.getApiInContext());
            List<BulkModelInfo> bulkModelInfoList = validateBulkModelInfoList(request.getBulkModelInfoList());

            List<BulkModelInfo> failedReasonExistedList = bulkModelInfoList
                    .stream()
                    .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                    .toList();

            Map<Boolean, List<BulkModelInfo>> modelDBValidatedList = bulkModelInfoList
                    .stream()
                    .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                    .collect(Collectors.partitioningBy(modelInfo -> {
                                try {
                                    if (modelDetailsRepository.existsByNameAndIsDeleted(modelInfo.getName(), false)) {
                                        modelInfo.setFailedReason("Model Details already existed In DB");
                                        return true;
                                    }
                                } catch (Exception e) {
                                    log.error("Error validating model existence in DB for {}: {}", modelInfo.getName(), e.getMessage());
                                    modelInfo.setFailedReason("DB validation error: " + e.getMessage());
                                    return true;
                                }
                                return false;
                            }
                    ));

            List<BulkModelInfo> uniqueModelRecordsToInsert = modelDBValidatedList.get(false);
            List<BulkModelInfo> duplicateModelsExistsInDB = modelDBValidatedList.get(true);

            failedList.addAll(duplicateModelsExistsInDB);
            failedList.addAll(failedReasonExistedList);

            if (!failedList.isEmpty()) {
                bulkJobService.markFailed(jobId, failedList.size());
            }

            if (!uniqueModelRecordsToInsert.isEmpty()) {
                insertUniqueModelRecords(jobId, uniqueModelRecordsToInsert, models, failedList);
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkModelCreation for jobId {}: {}", jobId, e.getMessage(), e);
        } finally {
            log.info("<-- ModelMngService bulkModelCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, models.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse();
            bulkCommonResponse.setCreated(models);
            bulkCommonResponse.setFailed(failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S1141"})
    private void insertUniqueModelRecords(String jobId, List<BulkModelInfo> uniqueModelRecordsToInsert, List<ModelDetails> models, List<BulkModelInfo> failedList) {
        int batchSize = 50;
        for (int start = 0; start < uniqueModelRecordsToInsert.size(); start += batchSize) {
            int end = Math.min(start + batchSize, uniqueModelRecordsToInsert.size());
            List<BulkModelInfo> batchInfos = uniqueModelRecordsToInsert.subList(start, end);

            try {
                List<ModelDetails> modelBatch = batchInfos.stream()
                        .map(uniqueModel -> {
                            ModelDetails model = GTMSCommonUtils.copyProperties(ModelDetails.class, uniqueModel);
                            model.setModelLogoUrl("");
                            model.setCreatedBy(GTMSCommonUtils.getUserName());
                            model.setUpdatedBy(GTMSCommonUtils.getUserName());
                            model.setCreatedTs(Timestamp.from(Instant.now()));
                            model.setUpdatedTs(Timestamp.from(Instant.now()));
                            model.setIsDeleted(false);
                            return model;
                        }).toList();

                List<ModelDetails> savedModelDetailsList = modelDetailsRepository.saveAll(modelBatch);
                models.addAll(savedModelDetailsList);
                bulkJobService.markSuccess(jobId, savedModelDetailsList.size());

                List<AuditDetails> batchAudits = new ArrayList<>();
                for (ModelDetails modelDetails : savedModelDetailsList) {
                    String auditMessage = "Model Created Successfully";
                    Changeset changeSet = GTMSCommonUtils.getChangeSet(modelDetails);
                    AuditDetails auditDetails = GTMSCommonUtils
                            .prepareAuditDetails(changeSet, modelDetails.getId(), EventType.MODEL, EventSubType.CREATE, auditMessage);
                    batchAudits.add(auditDetails);
                }
                if (!batchAudits.isEmpty()) {
                    try {
                        auditDetailsRepository.saveAll(batchAudits);
                    } catch (Exception auditEx) {
                        log.warn("Non-fatal: Failed to save batch audit details: {}", auditEx.getMessage(), auditEx);
                    }
                }
                log.info("Batch of {} models saved and audited successfully.", savedModelDetailsList.size());
            } catch (Exception batchEx) {
                log.error("Error processing model batch [{} to {}]: {}", start, end, batchEx.getMessage(), batchEx);
                batchInfos.forEach(info -> {
                    info.setFailedReason("Batch insert failed: " + batchEx.getMessage());
                    failedList.add(info);
                });
                bulkJobService.markFailed(jobId, batchInfos.size());
            }
        }
    }

    private List<BulkModelInfo> validateBulkModelInfoList( List<BulkModelInfo> bulkModelInfoList) {

        Set<String> seen = new HashSet<>();
        List<BulkModelInfo> filterBulkModelInfoList = bulkModelInfoList
                .stream()
                .map(info -> {
                    info.setFailedReason("");
                    if( !seen.add(info.getRowNo())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate row number in the given list ");
                    }
                    if( !seen.add(info.getName())){
                        info.setFailedReason(info.getFailedReason() + "Duplicate name in the given list ");
                    }
                    return info;
                })
                .toList();

        GTMSCommonUtils.applyConstraintValidations(filterBulkModelInfoList, BulkModelInfo::setFailedReason);

        return bulkModelInfoList;
    }

    /**
     * This evaluate() is intentionally left blank because:
     * - This is override form the ina-pay-common
     */
    @Override
    public void evaluate(ModelRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public ModelResponse processBulkModelDeletion(BulkDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ModelMngService processBulkModelDeletion()");
        List<BulkIdsInfo> validatedBulkIdsInfoList = validateBulkIdsInfo(request.getBulkIdsInfoList());
        List<ModelDetails> modelDetailsList = new ArrayList<>();
        List<BulkIdsInfo> successList = new ArrayList<>();
        validatedBulkIdsInfoList
                .stream()
                .filter(info -> !StringUtils.isNotBlank(info.getFailedReason()))
                .forEach(info -> {
                    ModelDetails modelDetails = modelDetailsRepository
                            .findByIdAndIsDeletedFalse(UUID.fromString(info.getId()))
                            .orElse(null);
                    List<DeviceDetails> deviceDetailsList = deviceDetailsRepository.findByModelId(UUID.fromString(info.getId()))
                            .stream()
                            .filter(details -> !details.getIsDeleted())
                            .toList();

                    if(modelDetails == null){
                        info.setFailedReason(messages.get(INVALID_MODEL_ID));
                    } else if(!deviceDetailsList.isEmpty()) {
                        info.setFailedReason(messages.get(MODEL_CAN_NOT_DELETED));
                    } else {
                        try {
                            modelDetailsList.add(modelDetails);
                            successList.add(info);
                        } catch (Exception exception) {
                            info.setFailedReason(exception.getMessage());
                        }
                    }
                });
        if(!modelDetailsList.isEmpty()){
            List<AuditDetails> auditDetailsList = modelDetailsList
                    .stream()
                    .map(modelDetails -> {
                        ModelDetails cloneModelDetails = GTMSCommonUtils.copyProperties(ModelDetails.class, modelDetails);
                        modelDetails.setIsDeleted(Boolean.TRUE);
                        modelDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                        modelDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                        String auditMessage = "Model Details Deleted Successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneModelDetails, modelDetails);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, modelDetails.getId(),
                                EventType.MODEL, EventSubType.DELETE, auditMessage);
                    }).toList();
            modelDetailsRepository.saveAll(modelDetailsList);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
        log.info("<-- Inside ModelMngService processBulkModelDeletion()");
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        })
                        .toList(),
                validatedBulkIdsInfoList.stream()
                        .filter(info -> StringUtils.isNotBlank(info.getFailedReason()))
                        .toList()
        );
        return prepareModelResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(), "Model Details Deleted Successfully");
    }
}

