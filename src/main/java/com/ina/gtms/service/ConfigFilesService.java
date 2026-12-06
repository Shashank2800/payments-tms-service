package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.ConfigFiles;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.model.CommonDeleteRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.configfiles.ConfigFilesResponse;
import com.ina.gtms.model.configfiles.ConfigFilesInfo;
import com.ina.gtms.model.common.GetRequest;
import com.ina.gtms.model.configfiles.ConfigFilesUpdateRequest;
import com.ina.gtms.model.configfiles.ConfigFilesCreateRequest;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.ConfigFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.CONFIG_FILES_ALREADY_EXISTS;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_CONFIG_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.NO_CHANGE_IN_CONFIG_INFO;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_ASSOCIATED_CONFIG_FILES_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.CONFIG_FILES_CANNOT_BE_DELETED;
import static com.ina.gtms.utils.GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;

@Slf4j
@Service
public class ConfigFilesService extends CommonValidator<ConfigFilesCreateRequest> {

    private final ConfigFilesRepository configFilesRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    @Autowired
    protected ConfigFilesService(InaPayMessages messages, ConfigFilesRepository configFilesRepository, AuditDetailsRepository auditDetailsRepository, MerchantDetailsRepository merchantDetailsRepository, ScheduleConfigFilesRepository scheduleConfigFilesRepository) {
        super(messages);
        this.configFilesRepository = configFilesRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
    }

    @Override
    public void evaluate(ConfigFilesCreateRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public ConfigFilesResponse addConfigFiles(ConfigFilesCreateRequest request){
        evaluate(request.getApiInContext());
        log.info("--> Started add config files......!");
        ConfigFilesInfo configFilesInfo = request.getConfigFilesInfo();
        UUID merchantId = UUID.fromString(configFilesInfo.getMerchantId());

        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        boolean isExists = configFilesRepository.existsByMerchantIdAndIsDeleted(merchantId, Boolean.FALSE);
        if (isExists){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    CONFIG_FILES_ALREADY_EXISTS, messages.get(CONFIG_FILES_ALREADY_EXISTS), new Throwable());
        }

        ConfigFiles configFilesToSave = prepareConfigFiles(configFilesInfo);
        ConfigFiles configFiles = configFilesRepository.save(configFilesToSave);

        String auditMessage = "ConfigFiles Created Successfully";
        log.info(auditMessage);
        Changeset changeSet = GTMSCommonUtils.getChangeSet(configFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, configFiles.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Add Config files audited successfully.....!");

        return prepareConfigFilesResponse(configFiles,request.getApiInContext().getInputRefId(),auditMessage);
    }

    private ConfigFiles prepareConfigFiles(ConfigFilesInfo configFilesInfo){
        ConfigFiles configFiles = new ConfigFiles();
        configFiles.setConfigInfo(configFilesInfo.getConfigInfo());
        configFiles.setMerchantId(UUID.fromString(configFilesInfo.getMerchantId()));
        configFiles.setCreatedBy(GTMSCommonUtils.getUserName());
        configFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        configFiles.setCreatedTs(Timestamp.from(Instant.now()));
        configFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        configFiles.setIsDeleted(Boolean.FALSE);
        return configFiles;
    }

    private ConfigFilesResponse prepareConfigFilesResponse(Object outputData, String inputRefId, String message){
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ConfigFilesResponse configFilesResponse = new ConfigFilesResponse();
        configFilesResponse.setApiOutContext(apiOutContext);
        if(outputData != null){
            configFilesResponse.setOutputData(outputData);
        }
        return configFilesResponse;
    }

    public ConfigFilesResponse fetchConfigFilesById(GetRequest request){
        evaluate(request.getApiInContext());
        UUID configFilesId = request.getGtmsCommonRequest().getId();
        log.info("--> Fetch config files by id : {}", configFilesId);
        ConfigFiles configFiles = configFilesRepository.findByIdAndIsDeletedFalse(configFilesId)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_CONFIG_ID, messages.get(INVALID_CONFIG_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(configFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("<-- Config files fetched successfully by id.....!");
        return prepareConfigFilesResponse(configFiles, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ConfigFilesResponse updateConfigFiles(ConfigFilesUpdateRequest request){
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating config files info.....!");
        UUID configFilesId = request.getGtmsCommonRequest().getId();
        ConfigFiles configFiles = configFilesRepository.findByIdAndIsDeletedFalse(configFilesId)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_CONFIG_ID, messages.get(INVALID_CONFIG_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(configFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        ConfigFiles cloneConfigFiles = GTMSCommonUtils.copyProperties(ConfigFiles.class, configFiles);
        String oldConfigInfo = GTMSCommonUtils.getChecksum(configFiles.getConfigInfo());
        String newConfigInfo = GTMSCommonUtils.getChecksum(request.getConfigInfo());

        if (oldConfigInfo.equals(newConfigInfo)){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_CONFIG_INFO, messages.get(NO_CHANGE_IN_CONFIG_INFO), new Throwable());
        }
        else {
            configFiles.setConfigInfo(request.getConfigInfo());
            configFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
            configFiles.setUpdatedTs(Timestamp.from(Instant.now()));
            ConfigFiles updatedConfigFiles = configFilesRepository.save(configFiles);
            String auditMessage = "Config files updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(cloneConfigFiles, updatedConfigFiles);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, updatedConfigFiles.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Updated Config files and also audited successfully.....!");

            return prepareConfigFilesResponse(updatedConfigFiles, request.getApiInContext().getInputRefId(), auditMessage);
        }

    }

    public ConfigFilesResponse deleteConfigFiles(CommonDeleteRequest request){
        evaluate(request.getApiInContext());
        log.info("--> Initiate delete config files....!");
        UUID configFilesId = request.getGtmsCommonRequest().getId();
        ConfigFiles configFiles = configFilesRepository.findByIdAndIsDeletedFalse(configFilesId)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_CONFIG_ID, messages.get(INVALID_CONFIG_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(configFiles.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        boolean isNotEligibleToDelete = scheduleConfigFilesRepository
                .existsByMerchantIdAndIsDeleted(configFiles.getMerchantId(), false);

        if(isNotEligibleToDelete){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    CONFIG_FILES_CANNOT_BE_DELETED, messages.get(CONFIG_FILES_CANNOT_BE_DELETED), new Throwable());
        }

        ConfigFiles cloneConfigFiles = GTMSCommonUtils.copyProperties(ConfigFiles.class, configFiles);
        configFiles.setIsDeleted(Boolean.TRUE);
        configFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        configFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        configFilesRepository.save(configFiles);
        String message = "Config files (" + configFiles.getId() +") deleted successfully";
        String auditMessage = "Config files deleted successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneConfigFiles, configFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, configFiles.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Deleted config files and also audited successfully.....!");

        return prepareConfigFilesResponse(null, request.getApiInContext().getInputRefId(), message);
    }

    public ConfigFilesResponse fetchAllConfigFiles(Request request){
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        log.info("--> Fetch all config files....!");
        List<ConfigFiles> sortedConfigFilesList = configFilesRepository
                .findAllByIsDeletedFalse()
                .stream()
                .filter(configFiles -> fetchedMerchantDetails == null || configFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                .sorted(Comparator.comparing(ConfigFiles::getUpdatedTs))
                .toList()
                .reversed();
        log.info("<-- Fetched all config files successfully....!");
        return prepareConfigFilesResponse(sortedConfigFilesList,request.getApiInContext().getInputRefId(),"All config files");
    }

    public ConfigFilesResponse fetchConfigFilesByMerchantId(GetRequest request){
        evaluate(request.getApiInContext());
        UUID merchantId = request.getGtmsCommonRequest().getId();
        log.info("--> Started fetching config files based on merchant id : {}", merchantId);
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        List<ConfigFiles> sortedConfigFilesList = configFilesRepository
                .findByMerchantIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(ConfigFiles::getUpdatedTs))
                .toList()
                .reversed();
        if (sortedConfigFilesList.isEmpty()){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_CONFIG_FILES_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_CONFIG_FILES_NOT_FOUND), new Throwable());
        }

        log.info("<-- Fetched All Config files based on merchant id successfully....!");
        return prepareConfigFilesResponse(sortedConfigFilesList,request.getApiInContext().getInputRefId(),"Merchant associated config files");
    }

}

