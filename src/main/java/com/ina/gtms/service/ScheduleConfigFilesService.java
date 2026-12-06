package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.ScheduleConfigFiles;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.enums.ScheduleConfigFilesStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.scheduleconfigfiles.*;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.ScheduleConfigFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;

import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.ArrayList;
import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;

import static com.ina.gtms.enums.EventSubType.RE_SCHEDULE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_MERCHANT_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_STORE_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_DEVICE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.SCHEDULE_CONFIG_FILES_ALREADY_EXISTS;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_SCHEDULE_CONFIG_FILES_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_ASSOCIATED_SCHEDULE_CONFIG_FILES_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.NO_CHANGE_IN_SCHEDULE_CONFIG_INFO;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_BLOCKED;
import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;
import static com.ina.gtms.utils.GTMSCommonUtils.validateSerialNumbersInfo;
import static com.ina.gtms.utils.GTMSCommonUtils.validateDates;
import static com.ina.gtms.utils.GTMSCommonUtils.validateBulkIdsInfo;
import static com.ina.gtms.utils.GTMSCommonUtils.checkAndValidateIfUserIsMerchant;
import static com.ina.gtms.utils.GTMSCommonUtils.fetchMerchantDetailsIfUserIsMerchant;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.utils.FcmSenderUtil;
import com.ina.gtms.utils.PaginationUtil;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import static java.util.Objects.isNull;

@Slf4j
@Service
public class ScheduleConfigFilesService extends CommonValidator<ScheduleConfigFilesCreateRequest> {

    private final ScheduleConfigFilesRepository scheduleConfigFilesRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final BulkJobService bulkJobService;

    private final Executor bulkExecutor;

    public static final int BULK_JOB_THRESHOLD = 25;

    @Autowired
    public ScheduleConfigFilesService(InaPayMessages messages,
            ScheduleConfigFilesRepository scheduleConfigFilesRepository,
            MerchantDetailsRepository merchantDetailsRepository,
            StoreDetailsRepository storeDetailsRepository,
            DeviceDetailsRepository deviceDetailsRepository,
            AuditDetailsRepository auditDetailsRepository,
            BulkJobService bulkJobService,
            @Qualifier("bulkExecutor") Executor bulkExecutor) {
        super(messages);
        this.scheduleConfigFilesRepository = scheduleConfigFilesRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    @Override
    public void evaluate(ScheduleConfigFilesCreateRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public ScheduleConfigFilesResponse addScheduleConfigFiles(ScheduleConfigFilesCreateRequest request) {
        evaluate(request.getApiInContext());
        log.info("---> Started add schedule config files.....!");
        ScheduleConfigFilesInfo sInfo = request.getScheduleConfigFilesInfo();
        validateDates(sInfo.getStatus().name(), sInfo.getValidFrom(), sInfo.getValidUpTo(), request.getApiInContext(),
                messages);
        UUID merchantId = UUID.fromString(sInfo.getMerchantId());
        UUID storeId = UUID.fromString(sInfo.getStoreId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        if (!storeDetails.getMerchantId().equals(merchantId)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }

        int total = (sInfo.getSerialNumbersInfo() != null) ? sInfo.getSerialNumbersInfo().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_CONFIG_FILES, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleConfigFilesCreation(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleConfigFilesResponse("bulk schedule config files job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<ScheduleConfigFiles> scheduleConfigFilesList = new ArrayList<>();
        List<SerialNumbersInfo> failedReasonExistedList = new ArrayList<>();
        List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());
        processScheduleConfigFilesBatch(serialNumbersInfo, sInfo, merchantId, storeId, request, scheduleConfigFilesList,
                failedReasonExistedList);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(scheduleConfigFilesList,
                failedReasonExistedList);
        log.info("<-- Add Schedule Config files audited successfully.....!");
        return prepareScheduleConfigFilesResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "Schedule Config Files Uploaded Successfully");
    }

    public void bulkScheduleConfigFilesCreation(String jobId, ScheduleConfigFilesCreateRequest request) {
        log.info("--> ScheduleConfigFilesService bulkScheduleConfigFilesCreation() for jobId: {}", jobId);
        List<ScheduleConfigFiles> createdList = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();
        try {
            ScheduleConfigFilesInfo sInfo = request.getScheduleConfigFilesInfo();
            UUID merchantId = UUID.fromString(sInfo.getMerchantId());
            UUID storeId = UUID.fromString(sInfo.getStoreId());
            List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());

            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < serialNumbersInfo.size(); start += batchSize) {
                int end = Math.min(start + batchSize, serialNumbersInfo.size());
                List<SerialNumbersInfo> batch = serialNumbersInfo.subList(start, end);

                List<ScheduleConfigFiles> batchCreated = new ArrayList<>();
                List<SerialNumbersInfo> batchFailed = new ArrayList<>();

                processScheduleConfigFilesBatch(batch, sInfo, merchantId, storeId, request, batchCreated, batchFailed);

                if (!batchFailed.isEmpty()) {
                    failedList.addAll(batchFailed);
                    bulkJobService.markFailed(jobId, batchFailed.size());
                }
                if (!batchCreated.isEmpty()) {
                    createdList.addAll(batchCreated);
                    bulkJobService.markSuccess(jobId, batchCreated.size());
                }
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkScheduleConfigFilesCreation for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- ScheduleConfigFilesService bulkScheduleConfigFilesCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(createdList, failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processScheduleConfigFilesBatch(List<SerialNumbersInfo> batch,
            ScheduleConfigFilesInfo sInfo,
            UUID merchantId,
            UUID storeId,
            ScheduleConfigFilesCreateRequest request,
            List<ScheduleConfigFiles> createdList,
            List<SerialNumbersInfo> failedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<SerialNumbersInfo> pendingValidation = new ArrayList<>();
        for (SerialNumbersInfo info : batch) {
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                failedList.add(info);
            } else {
                pendingValidation.add(info);
            }
        }

        if (pendingValidation.isEmpty()) {
            return;
        }

        List<String> serialNumbers = pendingValidation.stream()
                .map(SerialNumbersInfo::getSerialNumber)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();

        List<DeviceDetails> deviceDetailsList = deviceDetailsRepository
                .findAllBySerialNumberInAndIsDeleted(serialNumbers, false);
        Map<String, DeviceDetails> deviceMap = new HashMap<>();
        if (deviceDetailsList != null) {
            for (DeviceDetails d : deviceDetailsList) {
                if (d != null && d.getSerialNumber() != null) {
                    deviceMap.put(d.getSerialNumber(), d);
                }
            }
        }
        for (String sn : serialNumbers) {
            if (!deviceMap.containsKey(sn)) {
                DeviceDetails single = deviceDetailsRepository.findBySerialNumberAndIsDeleted(sn, false);
                if (single != null) {
                    deviceMap.put(sn, single);
                }
            }
        }

        List<ScheduleConfigFiles> existingList = scheduleConfigFilesRepository
                .findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(merchantId, storeId, serialNumbers);
        Set<String> existingScheduledSerials = new HashSet<>();
        if (existingList != null && !existingList.isEmpty()) {
            for (ScheduleConfigFiles f : existingList) {
                if (f != null && f.getSerialNumber() != null) {
                    existingScheduledSerials.add(f.getSerialNumber());
                }
            }
        } else {
            for (String sn : serialNumbers) {
                List<ScheduleConfigFiles> filesList = scheduleConfigFilesRepository
                        .findByMerchantIdAndSerialNumber(merchantId, sn)
                        .orElse(Collections.emptyList())
                        .stream()
                        .filter(f -> !Boolean.TRUE.equals(f.getIsDeleted()) && storeId.equals(f.getStoreId()))
                        .toList();
                for (ScheduleConfigFiles f : filesList) {
                    if (f != null && f.getSerialNumber() != null) {
                        existingScheduledSerials.add(f.getSerialNumber());
                    } else {
                        existingScheduledSerials.add(sn);
                    }
                }
            }
        }

        List<SerialNumbersInfo> eligibleToSave = new ArrayList<>();
        for (SerialNumbersInfo info : pendingValidation) {
            DeviceDetails device = deviceMap.get(info.getSerialNumber());
            if (device == null) {
                info.setFailedReason(messages.get(INVALID_DEVICE));
                failedList.add(info);
            } else if (StatusType.BLOCK.equals(device.getStatus())) {
                info.setFailedReason(messages.get(DEVICE_BLOCKED));
                failedList.add(info);
            } else if (existingScheduledSerials.contains(info.getSerialNumber())) {
                info.setFailedReason(messages.get(SCHEDULE_CONFIG_FILES_ALREADY_EXISTS));
                failedList.add(info);
            } else {
                eligibleToSave.add(info);
            }
        }

        if (eligibleToSave.isEmpty()) {
            return;
        }

        List<ScheduleConfigFiles> scheduleConfigFilesListToSave = eligibleToSave.stream()
                .map(serialNumberInfo -> prepareScheduleConfigFiles(serialNumberInfo, sInfo))
                .toList();

        List<ScheduleConfigFiles> persistedList = scheduleConfigFilesRepository.saveAll(scheduleConfigFilesListToSave);

        if (ScheduleConfigFilesStatus.ACTIVE.equals(sInfo.getStatus())) {
            List<String> fcmTokens = persistedList.stream()
                    .map(p -> deviceMap.get(p.getSerialNumber()))
                    .filter(d -> d != null && StringUtils.isNotBlank(d.getFcmAccessToken()))
                    .map(DeviceDetails::getFcmAccessToken)
                    .toList();
            if (!fcmTokens.isEmpty()) {
                FcmSenderUtil.pushNotificationToPosAsync(fcmTokens, ScheduledFiles.CONFIG_FILES.name());
            }
        }

        List<AuditDetails> auditDetailsList = persistedList.stream()
                .map(scheduleConfigFiles -> prepareAuditDetails(scheduleConfigFiles, request))
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);

        createdList.addAll(persistedList);
    }

    private AuditDetails prepareAuditDetails(ScheduleConfigFiles scheduleConfigFiles,
            ScheduleConfigFilesCreateRequest request) {
        String auditMessage = "Schedule Config Files Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(scheduleConfigFiles);
        return GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleConfigFiles.getId(), request.getEventType(),
                request.getEventSubType(), auditMessage);
    }

    private ScheduleConfigFiles prepareScheduleConfigFiles(SerialNumbersInfo serialNumbersInfo,
            ScheduleConfigFilesInfo sInfo) {
        ScheduleConfigFiles scheduleConfigFiles = GTMSCommonUtils.copyProperties(ScheduleConfigFiles.class, sInfo);
        scheduleConfigFiles.setSerialNumber(serialNumbersInfo.getSerialNumber());
        scheduleConfigFiles.setMerchantId(UUID.fromString(sInfo.getMerchantId()));
        scheduleConfigFiles.setStoreId(UUID.fromString(sInfo.getStoreId()));
        scheduleConfigFiles.setScheduleConfigInfo(sInfo.getScheduleConfigInfo());
        scheduleConfigFiles.setStatus(sInfo.getStatus());
        scheduleConfigFiles.setCreatedBy(GTMSCommonUtils.getUserName());
        scheduleConfigFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduleConfigFiles.setCreatedTs(Timestamp.from(Instant.now()));
        scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        scheduleConfigFiles.setIsDeleted(Boolean.FALSE);
        return scheduleConfigFiles;
    }

    private ScheduleConfigFilesResponse prepareScheduleConfigFilesResponse(Object outputData, String inputRefId,
            String message) {
        return prepareScheduleConfigFilesResponse(outputData, inputRefId, message, null);
    }

    private ScheduleConfigFilesResponse prepareScheduleConfigFilesResponse(Object outputData, String inputRefId,
            String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ScheduleConfigFilesResponse scheduleConfigFilesResponse = new ScheduleConfigFilesResponse();
        scheduleConfigFilesResponse.setApiOutContext(apiOutContext);
        if (outputData != null) {
            scheduleConfigFilesResponse.setOutputData(outputData);
        }
        scheduleConfigFilesResponse.setPageDetails(pageDetails);
        return scheduleConfigFilesResponse;
    }

    public ScheduleConfigFilesResponse fetchScheduleConfigFilesById(ScheduleConfigFilesGetRequest request) {
        evaluate(request.getApiInContext());
        UUID scheduleConfigFilesId = request.getGtmsCommonRequest().getId();
        log.info("--> Fetch schedule config files by id : {}", scheduleConfigFilesId);
        ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesRepository
                .findByIdAndIsDeletedFalse(scheduleConfigFilesId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_CONFIG_FILES_ID, messages.get(INVALID_SCHEDULE_CONFIG_FILES_ID),
                        new Throwable()));
        checkAndValidateIfUserIsMerchant(scheduleConfigFiles.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        log.info("<-- Schedule config files fetched successfully by id.....!");
        return prepareScheduleConfigFilesResponse(scheduleConfigFiles,
                request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ScheduleConfigFilesResponse updateScheduleConfigFiles(ScheduleConfigFilesUpdateRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating schedule config files info.....!");
        UUID scheduleConfigFilesId = request.getGtmsCommonRequest().getId();

        ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesRepository
                .findByIdAndIsDeletedFalse(scheduleConfigFilesId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_CONFIG_FILES_ID, messages.get(INVALID_SCHEDULE_CONFIG_FILES_ID),
                        new Throwable()));
        checkAndValidateIfUserIsMerchant(scheduleConfigFiles.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        validateDates(request.getStatus().name(), request.getValidFrom(), request.getValidUpTo(),
                request.getApiInContext(), messages);
        ScheduleConfigFiles cloneScheduleConfigFiles = GTMSCommonUtils.copyProperties(ScheduleConfigFiles.class,
                scheduleConfigFiles);
        String oldScheduleConfigInfo = GTMSCommonUtils.getChecksum(scheduleConfigFiles.getScheduleConfigInfo());
        String newScheduleConfigInfo = GTMSCommonUtils.getChecksum(request.getScheduleConfigInfo());

        if (oldScheduleConfigInfo.equals(newScheduleConfigInfo) && !request.getEventSubType().equals(RE_SCHEDULE)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_SCHEDULE_CONFIG_INFO, messages.get(NO_CHANGE_IN_SCHEDULE_CONFIG_INFO),
                    new Throwable());
        } else {
            scheduleConfigFiles.setScheduleConfigInfo(request.getScheduleConfigInfo());
            scheduleConfigFiles.setValidFrom(request.getValidFrom());
            scheduleConfigFiles.setValidUpTo(request.getValidUpTo());
            scheduleConfigFiles.setStatus(request.getStatus());
            scheduleConfigFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
            scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
            ScheduleConfigFiles updatedScheduleConfigFiles = scheduleConfigFilesRepository.save(scheduleConfigFiles);
            if (scheduleConfigFiles.getStatus().equals(ScheduleConfigFilesStatus.ACTIVE)) {
                DeviceDetails deviceDetails = deviceDetailsRepository
                        .findBySerialNumberAndIsDeleted(scheduleConfigFiles.getSerialNumber(), false);
                if (deviceDetails.getFcmAccessToken() != null) {
                    pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.CONFIG_FILES.name());
                }
            }
            String auditMessage = "Schedule config files updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleConfigFiles, updatedScheduleConfigFiles);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset,
                    updatedScheduleConfigFiles.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Updated schedule config files and also audited successfully.....!");

            return prepareScheduleConfigFilesResponse(updatedScheduleConfigFiles,
                    request.getApiInContext().getInputRefId(), auditMessage);
        }

    }

    public ScheduleConfigFilesResponse deleteScheduleConfigFiles(ScheduleConfigFilesDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate delete schedule config files....!");
        int total = (request.getScheduleConfigFilesIds() != null) ? request.getScheduleConfigFilesIds().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_CONFIG_FILES, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleConfigFilesDeletion(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleConfigFilesResponse("bulk schedule config files delete job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<BulkIdsInfo> scheduleConfigFilesIds = validateBulkIdsInfo(request.getScheduleConfigFilesIds());
        List<BulkIdsInfo> successList = new ArrayList<>();
        List<BulkIdsInfo> failedList = new ArrayList<>();

        processDeleteScheduleConfigFilesBatch(scheduleConfigFilesIds, request, successList, failedList);

        log.info("<-- Deleted schedule config files and also audited successfully.....!");
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        }).toList(),
                failedList);
        return prepareScheduleConfigFilesResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "Schedule configFiles deleted successfully");
    }

    private static ScheduleConfigFilesResponse getScheduleConfigFilesResponse(String message, String inputRefId, BulkJobStatus bulkJobStatus) {
        ScheduleConfigFilesResponse response = new ScheduleConfigFilesResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    public void bulkScheduleConfigFilesDeletion(String jobId, ScheduleConfigFilesDeleteRequest request) {
        log.info("--> ScheduleConfigFilesService bulkScheduleConfigFilesDeletion() for jobId: {}", jobId);
        List<BulkIdsInfo> allSuccessList = new ArrayList<>();
        List<BulkIdsInfo> allFailedList = new ArrayList<>();
        try {
            List<BulkIdsInfo> scheduleConfigFilesIds = validateBulkIdsInfo(request.getScheduleConfigFilesIds());
            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < scheduleConfigFilesIds.size(); start += batchSize) {
                int end = Math.min(start + batchSize, scheduleConfigFilesIds.size());
                List<BulkIdsInfo> batch = scheduleConfigFilesIds.subList(start, end);

                List<BulkIdsInfo> batchSuccess = new ArrayList<>();
                List<BulkIdsInfo> batchFailed = new ArrayList<>();

                processDeleteScheduleConfigFilesBatch(batch, request, batchSuccess, batchFailed);

                if (!batchFailed.isEmpty()) {
                    allFailedList.addAll(batchFailed);
                    bulkJobService.markFailed(jobId, batchFailed.size());
                }
                if (!batchSuccess.isEmpty()) {
                    allSuccessList.addAll(batchSuccess);
                    bulkJobService.markSuccess(jobId, batchSuccess.size());
                }
            }
        } catch (Exception e) {
            log.error("Unexpected error in bulkScheduleConfigFilesDeletion for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- ScheduleConfigFilesService bulkScheduleConfigFilesDeletion() finished for jobId: {}, success: {}, failed: {}",
                    jobId, allSuccessList.size(), allFailedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                    allSuccessList.stream()
                            .map(info -> {
                                info.setFailedReason(null);
                                return info;
                            }).toList(),
                    allFailedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    @SuppressWarnings({"java:S3776", "java:S1141"})
    private void processDeleteScheduleConfigFilesBatch(List<BulkIdsInfo> batch,
            ScheduleConfigFilesDeleteRequest request,
            List<BulkIdsInfo> batchSuccessList,
            List<BulkIdsInfo> batchFailedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<ScheduleConfigFiles> entitiesToSoftDelete = new ArrayList<>();
        for (BulkIdsInfo info : batch) {
            if (info == null) {
                continue;
            }
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                batchFailedList.add(info);
                continue;
            }
            if (StringUtils.isBlank(info.getId())) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_CONFIG_FILES_ID));
                batchFailedList.add(info);
                continue;
            }
            try {
                ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesRepository
                        .findByIdAndIsDeletedFalse(UUID.fromString(info.getId()))
                        .orElse(null);
                if (scheduleConfigFiles == null) {
                    info.setFailedReason(messages.get(INVALID_SCHEDULE_CONFIG_FILES_ID));
                    batchFailedList.add(info);
                } else {
                    checkAndValidateIfUserIsMerchant(scheduleConfigFiles.getMerchantId(),
                            request.getApiInContext(), merchantDetailsRepository, messages);
                    entitiesToSoftDelete.add(scheduleConfigFiles);
                    batchSuccessList.add(info);
                }
            } catch (Exception exception) {
                info.setFailedReason(exception.getMessage());
                batchFailedList.add(info);
            }
        }

        if (!entitiesToSoftDelete.isEmpty()) {
            List<AuditDetails> auditDetailsList = entitiesToSoftDelete
                    .stream()
                    .map(scheduleConfigFiles -> {
                        ScheduleConfigFiles cloneScheduleConfigFiles = GTMSCommonUtils
                                .copyProperties(ScheduleConfigFiles.class, scheduleConfigFiles);
                        scheduleConfigFiles.setIsDeleted(Boolean.TRUE);
                        scheduleConfigFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
                        scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                        String auditMessage = "Schedule configFiles deleted successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleConfigFiles,
                                scheduleConfigFiles);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, scheduleConfigFiles.getId(),
                                request.getEventType(), request.getEventSubType(), auditMessage);
                    }).toList();
            scheduleConfigFilesRepository.saveAll(entitiesToSoftDelete);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
    }

    public ScheduleConfigFilesResponse fetchAllScheduleConfigFiles(PaginationRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(),
                merchantDetailsRepository, messages);
        log.info("--> Fetch all schedule config files....!");
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleConfigFiles> page;
        if (fetchedMerchantDetails != null) {
            page = scheduleConfigFilesRepository.findAllByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId(),
                    pageable);
        } else {
            page = scheduleConfigFilesRepository.findAllByIsDeletedFalse(pageable);
        }

        List<ScheduleConfigFiles> sortedScheduleConfigFilesList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedScheduleConfigFilesList = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedScheduleConfigFilesList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedScheduleConfigFilesList = scheduleConfigFilesRepository
                    .findAllByIsDeletedFalse()
                    .stream()
                    .filter(scheduleConfigFiles -> fetchedMerchantDetails == null
                            || scheduleConfigFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                    .sorted(Comparator.comparing(ScheduleConfigFiles::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        log.info("<-- Fetched all schedule config files successfully....!");
        return prepareScheduleConfigFilesResponse(sortedScheduleConfigFilesList,
                request.getApiInContext().getInputRefId(), "All schedule config files", pageDetails);
    }

    public ScheduleConfigFilesResponse fetchScheduleConfigFilesByStoreId(ScheduleConfigFilesGetRequest request) {
        evaluate(request.getApiInContext());
        UUID storeId = request.getGtmsCommonRequest().getId();
        log.info("--> Started fetching schedule config files based on store id : {}", storeId);
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));
        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleConfigFiles> page = scheduleConfigFilesRepository.findAllByStoreIdAndIsDeletedFalse(storeId,
                pageable);
        List<ScheduleConfigFiles> sortedScheduleConfigFilesList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedScheduleConfigFilesList = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedScheduleConfigFilesList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedScheduleConfigFilesList = scheduleConfigFilesRepository
                    .findByStoreIdAndIsDeleted(storeId, Boolean.FALSE)
                    .orElse(Collections.emptyList())
                    .stream()
                    .sorted(Comparator.comparing(ScheduleConfigFiles::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        if (sortedScheduleConfigFilesList.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_SCHEDULE_CONFIG_FILES_NOT_FOUND,
                    messages.get(STORE_ASSOCIATED_SCHEDULE_CONFIG_FILES_NOT_FOUND), new Throwable());
        }

        log.info("<-- Fetched all schedule config files based on store id successfully.....!");
        return prepareScheduleConfigFilesResponse(sortedScheduleConfigFilesList,
                request.getApiInContext().getInputRefId(), "Store associated schedule config files", pageDetails);
    }

    public ScheduleConfigFilesResponse fetchScheduleConfigFilesForTerminal(
            ScheduleConfigFilesForTerminalRequest request) {
        evaluate(request.getApiInContext());
        String serialNumber = request.getSerialNumber();
        log.info("--> Started fetching schedule config files for terminal based on serial number : {}", serialNumber);

        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        List<ScheduleConfigFiles> scheduleConfigFilesList = scheduleConfigFilesRepository
                .findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(ScheduleConfigFilesStatus.ACTIVE))
                .sorted(Comparator.comparing(ScheduleConfigFiles::getUpdatedTs))
                .toList()
                .reversed();

        if (scheduleConfigFilesList.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND,
                    messages.get(ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND), new Throwable());
        } else {
            ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesList.getFirst();

            log.info("<-- Fetched all schedule config files for terminal based on serial number successfully.....!");
            return prepareScheduleConfigFilesResponse(scheduleConfigFiles,
                    request.getApiInContext().getInputRefId(),
                    "Serial number associated schedule config files files for terminal");
        }
    }

    public ScheduleConfigFilesResponse updateScheduleConfigFilesAcknowledgement(CommonScheduleAckRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating schedule config files status based on the acknowledgement.....!");

        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        List<ScheduleConfigFiles> scheduleConfigFilesList = scheduleConfigFilesRepository
                .findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(ScheduleConfigFilesStatus.ACTIVE))
                .sorted(Comparator.comparing(ScheduleConfigFiles::getUpdatedTs))
                .toList()
                .reversed();

        if (scheduleConfigFilesList.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND,
                    messages.get(ACTIVE_STATUS_SCHEDULE_CONFIG_FILES_ARE_NOT_FOUND), new Throwable());
        } else {
            ScheduleConfigFiles scheduleConfigFiles = scheduleConfigFilesList.getFirst();
            ScheduleConfigFiles cloneScheduleConfigFiles = GTMSCommonUtils.copyProperties(ScheduleConfigFiles.class,
                    scheduleConfigFiles);
            scheduleConfigFiles.setStatus(ScheduleConfigFilesStatus.COMPLETED);
            scheduleConfigFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
            scheduleConfigFiles.setUpdatedTs(Timestamp.from(Instant.now()));
            ScheduleConfigFiles updatedScheduleConfigFiles = scheduleConfigFilesRepository.save(scheduleConfigFiles);
            String message = "Schedule config files status of (" + updatedScheduleConfigFiles.getSerialNumber()
                    + ") updated successfully";
            String auditMessage = "Schedule config files status updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleConfigFiles, updatedScheduleConfigFiles);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset,
                    updatedScheduleConfigFiles.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);

            log.info("<-- Schedule config file status updated and audited successfully....!");
            return prepareScheduleConfigFilesResponse(null, request.getApiInContext().getInputRefId(), message);
        }

    }

}
