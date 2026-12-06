package com.ina.gtms.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.AuditDetails;
import com.ina.gtms.entity.DeviceDetails;
import com.ina.gtms.entity.SchedulePackageFiles;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.entity.PackageFiles;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.enums.SchedulePackageFilesStatus;
import com.ina.gtms.enums.ScheduledFiles;
import com.ina.gtms.enums.StatusType;
import com.ina.gtms.exception.CommonFileUploadException;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.schedulepackagefiles.*;
import com.ina.gtms.repository.StoreDetailsRepository;
import com.ina.gtms.repository.SchedulePackageFilesRepository;
import com.ina.gtms.repository.MerchantDetailsRepository;
import com.ina.gtms.repository.DeviceDetailsRepository;
import com.ina.gtms.repository.AuditDetailsRepository;
import com.ina.gtms.repository.PackageFilesRepository;

import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.SCHEDULE_PACKAGE_FILES_ALREADY_EXISTS;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_SCHEDULE_PACKAGE_FILES_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.NO_CHANGE_IN_LIST_OF_FILES;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_BLOCKED;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.DEVICE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_ALLOWED;
import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;
import static com.ina.gtms.utils.GTMSCommonUtils.*;
import static com.ina.gtms.utils.GTMSCommonUtils.convertListOfFilesDataToFilesDataListObject;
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
public class SchedulePackageFilesService extends CommonValidator<SchedulePackageFilesCreateRequest> {

    private final SchedulePackageFilesRepository schedulePackageFilesRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final PackageFilesRepository packageFilesRepository;

    private final BulkJobService bulkJobService;

    private final Executor bulkExecutor;

    public static final int BULK_JOB_THRESHOLD = 25;

    @Autowired
    public SchedulePackageFilesService(InaPayMessages messages,
            SchedulePackageFilesRepository schedulePackageFilesRepository,
            MerchantDetailsRepository merchantDetailsRepository,
            StoreDetailsRepository storeDetailsRepository,
            DeviceDetailsRepository deviceDetailsRepository,
            AuditDetailsRepository auditDetailsRepository,
            PackageFilesRepository packageFilesRepository,
            BulkJobService bulkJobService,
            @Qualifier("bulkExecutor") Executor bulkExecutor) {
        super(messages);
        this.schedulePackageFilesRepository = schedulePackageFilesRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.packageFilesRepository = packageFilesRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    @Override
    public void evaluate(SchedulePackageFilesCreateRequest request) throws CommonValidationException {
        // Intentionally left blank
    }

    public SchedulePackageFilesResponse addSchedulePackageFiles(SchedulePackageFilesCreateRequest request) {
        evaluate(request.getApiInContext());
        log.info("---> Started add schedule package files.....!");
        SchedulePackageFilesInfo sInfo = request.getSchedulePackageFilesInfo();
        String inputRefId = request.getApiInContext().getInputRefId();
        validateDates(sInfo.getStatus().name(), sInfo.getValidFrom(), sInfo.getValidUpTo(), request.getApiInContext(),
                messages);
        UUID merchantId = UUID.fromString(sInfo.getMerchantId());
        UUID storeId = UUID.fromString(sInfo.getStoreId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_MERCHANT_ID,
                        messages.get(INVALID_MERCHANT_ID), new Throwable()));
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(inputRefId, INVALID_STORE_ID,
                        messages.get(INVALID_STORE_ID), new Throwable()));

        if (!storeDetails.getMerchantId().equals(merchantId)) {
            throw new CommonValidationException(inputRefId, STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }
        if (checkHowManyFilesAllowed(sInfo.getFileType()) < sInfo.getListOfFilesId().size()) {
            throw new CommonValidationException(inputRefId, DEVICE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_ALLOWED,
                    messages.get(DEVICE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_ALLOWED), new Throwable());
        }

        List<FilesData> filesDataList = getFilesDataListMerchantLevel(merchantId, sInfo.getFileType(),
                sInfo.getListOfFilesId(), inputRefId);

        int total = (sInfo.getSerialNumbersInfo() != null) ? sInfo.getSerialNumbersInfo().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_PACKAGE_FILES, total);
            CompletableFuture.runAsync(
                    () -> bulkSchedulePackageFilesCreation(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getSchedulePackageFilesResponse("bulk schedule package files job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<SchedulePackageFiles> schedulePackageFilesList = new ArrayList<>();
        List<SerialNumbersInfo> failedReasonExistedList = new ArrayList<>();
        List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());
        processSchedulePackageFilesBatch(serialNumbersInfo, sInfo, merchantId, storeId, filesDataList, request,
                schedulePackageFilesList, failedReasonExistedList);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(schedulePackageFilesList,
                failedReasonExistedList);
        log.info("<-- Add Schedule Package files audited successfully.....!");
        return prepareSchedulePackageFilesResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "Schedule Package Files Uploaded Successfully");
    }

    public void bulkSchedulePackageFilesCreation(String jobId, SchedulePackageFilesCreateRequest request) {
        log.info("--> SchedulePackageFilesService bulkSchedulePackageFilesCreation() for jobId: {}", jobId);
        List<SchedulePackageFiles> createdList = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();
        try {
            SchedulePackageFilesInfo sInfo = request.getSchedulePackageFilesInfo();
            String inputRefId = request.getApiInContext().getInputRefId();
            UUID merchantId = UUID.fromString(sInfo.getMerchantId());
            UUID storeId = UUID.fromString(sInfo.getStoreId());
            List<FilesData> filesDataList = getFilesDataListMerchantLevel(merchantId, sInfo.getFileType(),
                    sInfo.getListOfFilesId(), inputRefId);
            List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());

            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < serialNumbersInfo.size(); start += batchSize) {
                int end = Math.min(start + batchSize, serialNumbersInfo.size());
                List<SerialNumbersInfo> batch = serialNumbersInfo.subList(start, end);

                List<SchedulePackageFiles> batchCreated = new ArrayList<>();
                List<SerialNumbersInfo> batchFailed = new ArrayList<>();

                processSchedulePackageFilesBatch(batch, sInfo, merchantId, storeId, filesDataList, request,
                        batchCreated, batchFailed);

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
            log.error("Unexpected error in bulkSchedulePackageFilesCreation for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- SchedulePackageFilesService bulkSchedulePackageFilesCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(createdList, failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processSchedulePackageFilesBatch(List<SerialNumbersInfo> batch,
            SchedulePackageFilesInfo sInfo,
            UUID merchantId,
            UUID storeId,
            List<FilesData> filesDataList,
            SchedulePackageFilesCreateRequest request,
            List<SchedulePackageFiles> createdList,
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

        List<SchedulePackageFiles> existingList = schedulePackageFilesRepository
                .findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(merchantId, storeId, serialNumbers);
        Set<String> existingScheduledSerials = new HashSet<>();
        if (existingList != null && !existingList.isEmpty()) {
            for (SchedulePackageFiles f : existingList) {
                if (f != null && f.getSerialNumber() != null) {
                    existingScheduledSerials.add(f.getSerialNumber());
                }
            }
        } else {
            for (String sn : serialNumbers) {
                List<SchedulePackageFiles> filesList = schedulePackageFilesRepository
                        .findByMerchantIdAndSerialNumber(merchantId, sn)
                        .orElse(Collections.emptyList())
                        .stream()
                        .filter(f -> !Boolean.TRUE.equals(f.getIsDeleted()) && storeId.equals(f.getStoreId()))
                        .toList();
                for (SchedulePackageFiles f : filesList) {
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
                info.setFailedReason(messages.get(SCHEDULE_PACKAGE_FILES_ALREADY_EXISTS));
                failedList.add(info);
            } else {
                eligibleToSave.add(info);
            }
        }

        if (eligibleToSave.isEmpty()) {
            return;
        }

        List<SchedulePackageFiles> schedulePackageFilesListToSave = eligibleToSave.stream()
                .map(serialNumberInfo -> prepareSchedulePackageFiles(serialNumberInfo, sInfo, filesDataList,
                        request.getApiInContext().getInputRefId()))
                .toList();

        List<SchedulePackageFiles> persistedList = schedulePackageFilesRepository
                .saveAll(schedulePackageFilesListToSave)
                .stream()
                .map(schedulePackageFiles -> {
                    schedulePackageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(
                            schedulePackageFiles.getListOfFilesData(), request.getApiInContext().getInputRefId()));
                    return schedulePackageFiles;
                })
                .toList();

        if (SchedulePackageFilesStatus.ACTIVE.equals(sInfo.getStatus())) {
            List<String> fcmTokens = persistedList.stream()
                    .map(p -> deviceMap.get(p.getSerialNumber()))
                    .filter(d -> d != null && StringUtils.isNotBlank(d.getFcmAccessToken()))
                    .map(DeviceDetails::getFcmAccessToken)
                    .toList();
            if (!fcmTokens.isEmpty()) {
                FcmSenderUtil.pushNotificationToPosAsync(fcmTokens, ScheduledFiles.PACKAGE_FILES.name());
            }
        }

        List<AuditDetails> auditDetailsList = persistedList.stream()
                .map(schedulePackageFiles -> prepareAuditDetails(schedulePackageFiles, request))
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);

        createdList.addAll(persistedList);
    }

    private List<FilesData> getFilesDataListMerchantLevel(UUID merchantId, FileType fileType,
            List<String> listOfFilesId, String inputRefId) {
        PackageFiles packageFiles = packageFilesRepository
                .findByMerchantIdAndFileTypeAndIsDeleted(merchantId, fileType, false).orElse(null);
        if (packageFiles == null) {
            throw new CommonValidationException(inputRefId, MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND,
                    messages.get(MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND), new Throwable());
        }
        List<FilesData> filesDataList = convertListOfFilesDataToFilesDataListObject(packageFiles.getListOfFilesData(),
                inputRefId)
                .stream()
                .filter(filesData -> listOfFilesId.contains(filesData.getFileId()))
                .toList();

        if (filesDataList.isEmpty()) {
            throw new CommonValidationException(inputRefId, MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND,
                    messages.get(MERCHANT_ASSOCIATED_PACKAGE_FILES_AND_FILE_TYPE_NOT_FOUND), new Throwable());
        }
        return filesDataList;
    }

    private AuditDetails prepareAuditDetails(SchedulePackageFiles schedulePackageFiles,
            SchedulePackageFilesCreateRequest request) {
        String auditMessage = "Schedule Package Files Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(schedulePackageFiles);
        return GTMSCommonUtils.prepareAuditDetails(changeSet, schedulePackageFiles.getId(), request.getEventType(),
                request.getEventSubType(), auditMessage);
    }

    private SchedulePackageFiles prepareSchedulePackageFiles(SerialNumbersInfo serialNumbersInfo,
            SchedulePackageFilesInfo sInfo, List<FilesData> filesDataList, String inputRefId) {
        SchedulePackageFiles schedulePackageFiles = GTMSCommonUtils.copyProperties(SchedulePackageFiles.class, sInfo);
        schedulePackageFiles.setSerialNumber(serialNumbersInfo.getSerialNumber());
        schedulePackageFiles.setMerchantId(UUID.fromString(sInfo.getMerchantId()));
        schedulePackageFiles.setStoreId(UUID.fromString(sInfo.getStoreId()));
        schedulePackageFiles.setFileType(sInfo.getFileType());
        schedulePackageFiles.setInstallationType(sInfo.getInstallationType());
        List<String> listOfFilesData = new ArrayList<>();
        for (FilesData filesData : filesDataList) {
            try {
                listOfFilesData.add(OBJECT_MAPPER.writeValueAsString(filesData));
            } catch (JsonProcessingException exception) {
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        inputRefId);
            }
        }
        schedulePackageFiles.setListOfFilesData(listOfFilesData);
        schedulePackageFiles.setStatus(sInfo.getStatus());
        schedulePackageFiles.setCreatedBy(GTMSCommonUtils.getUserName());
        schedulePackageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        schedulePackageFiles.setCreatedTs(Timestamp.from(Instant.now()));
        schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        schedulePackageFiles.setIsDeleted(Boolean.FALSE);
        return schedulePackageFiles;
    }

    private SchedulePackageFilesResponse prepareSchedulePackageFilesResponse(Object outputData, String inputRefId,
            String message) {
        return prepareSchedulePackageFilesResponse(outputData, inputRefId, message, null);
    }

    private SchedulePackageFilesResponse prepareSchedulePackageFilesResponse(Object outputData, String inputRefId,
            String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        SchedulePackageFilesResponse schedulePackageFilesResponse = new SchedulePackageFilesResponse();
        schedulePackageFilesResponse.setApiOutContext(apiOutContext);
        if (outputData != null) {
            schedulePackageFilesResponse.setOutputData(outputData);
        }
        schedulePackageFilesResponse.setPageDetails(pageDetails);
        return schedulePackageFilesResponse;
    }

    public SchedulePackageFilesResponse fetchSchedulePackageFilesById(SchedulePackageFilesGetRequest request) {
        evaluate(request.getApiInContext());
        UUID schedulePackageFilesId = request.getGtmsCommonRequest().getId();
        log.info("--> Fetch schedule package files by id : {}", schedulePackageFilesId);
        SchedulePackageFiles schedulePackageFiles = schedulePackageFilesRepository
                .findByIdAndIsDeletedFalse(schedulePackageFilesId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_PACKAGE_FILES_ID, messages.get(INVALID_SCHEDULE_PACKAGE_FILES_ID),
                        new Throwable()));
        checkAndValidateIfUserIsMerchant(schedulePackageFiles.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        schedulePackageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(
                schedulePackageFiles.getListOfFilesData(), request.getApiInContext().getInputRefId()));
        log.info("<-- Schedule package files fetched successfully by id.....!");
        return prepareSchedulePackageFilesResponse(schedulePackageFiles,
                request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public SchedulePackageFilesResponse updateSchedulePackageFiles(SchedulePackageFilesUpdateRequest request) {
        evaluate(request.getApiInContext());
        String inputRefId = request.getApiInContext().getInputRefId();
        log.info("--> Initiate updating schedule package files info.....!");
        UUID schedulePackageFilesId = request.getGtmsCommonRequest().getId();

        SchedulePackageFiles schedulePackageFiles = schedulePackageFilesRepository
                .findByIdAndIsDeletedFalse(schedulePackageFilesId)
                .orElseThrow(() -> new CommonValidationException(inputRefId,
                        INVALID_SCHEDULE_PACKAGE_FILES_ID, messages.get(INVALID_SCHEDULE_PACKAGE_FILES_ID),
                        new Throwable()));

        checkAndValidateIfUserIsMerchant(schedulePackageFiles.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        validateDates(request.getStatus().name(), request.getValidFrom(), request.getValidUpTo(),
                request.getApiInContext(), messages);
        SchedulePackageFiles cloneSchedulePackageFiles = GTMSCommonUtils.copyProperties(SchedulePackageFiles.class,
                schedulePackageFiles);

        List<FilesData> filesDataList = convertListOfFilesDataToFilesDataListObject(
                schedulePackageFiles.getListOfFilesData(), inputRefId);

        List<String> listOfFilesData = new ArrayList<>();
        List<FilesData> filesDataListInMerchantLevel;
        if (request.getFileType().equals(schedulePackageFiles.getFileType())) {
            if (request.getInstallationType().equals(schedulePackageFiles.getInstallationType())
                    && !request.getEventSubType().equals(RE_SCHEDULE)) {
                List<String> convertedListIds = filesDataList
                        .stream()
                        .map(FilesData::getFileId)
                        .toList();
                boolean sameIds = new HashSet<>(convertedListIds).equals(new HashSet<>(request.getListOfFilesId()));
                if (sameIds) {
                    throw new CommonValidationException(inputRefId,
                            NO_CHANGE_IN_LIST_OF_FILES, messages.get(NO_CHANGE_IN_LIST_OF_FILES), new Throwable());
                }
            } else {
                schedulePackageFiles.setInstallationType(request.getInstallationType());
            }
            filesDataListInMerchantLevel = getFilesDataListMerchantLevel(schedulePackageFiles.getMerchantId(),
                    schedulePackageFiles.getFileType(), request.getListOfFilesId(), inputRefId);
        } else {
            schedulePackageFiles.setFileType(request.getFileType());
            schedulePackageFiles.setInstallationType(request.getInstallationType());
            filesDataListInMerchantLevel = getFilesDataListMerchantLevel(schedulePackageFiles.getMerchantId(),
                    request.getFileType(), request.getListOfFilesId(), inputRefId);
        }

        for (FilesData filesData : filesDataListInMerchantLevel) {
            try {
                listOfFilesData.add(OBJECT_MAPPER.writeValueAsString(filesData));
            } catch (JsonProcessingException exception) {
                throw new CommonFileUploadException(exception.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(),
                        inputRefId);
            }
        }
        schedulePackageFiles.setListOfFilesData(listOfFilesData);
        schedulePackageFiles.setValidFrom(request.getValidFrom());
        schedulePackageFiles.setValidUpTo(request.getValidUpTo());
        schedulePackageFiles.setStatus(request.getStatus());
        schedulePackageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
        schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
        SchedulePackageFiles updatedSchedulePackageFiles = schedulePackageFilesRepository.save(schedulePackageFiles);
        if (request.getStatus().equals(SchedulePackageFilesStatus.ACTIVE)) {
            DeviceDetails deviceDetails = deviceDetailsRepository
                    .findBySerialNumberAndIsDeleted(updatedSchedulePackageFiles.getSerialNumber(), false);
            if (deviceDetails.getFcmAccessToken() != null) {
                pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.PACKAGE_FILES.name());
            }
        }
        updatedSchedulePackageFiles.setFilesDataList(convertListOfFilesDataToFilesDataListObject(
                updatedSchedulePackageFiles.getListOfFilesData(), inputRefId));
        String auditMessage = "Schedule package files updated successfully";
        log.info(auditMessage);
        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneSchedulePackageFiles, updatedSchedulePackageFiles);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, updatedSchedulePackageFiles.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Updated schedule package files and also audited successfully.....!");

        return prepareSchedulePackageFilesResponse(updatedSchedulePackageFiles, inputRefId, auditMessage);

    }

    public SchedulePackageFilesResponse deleteSchedulePackageFiles(SchedulePackageFilesDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate delete schedule package files....!");
        int total = (request.getSchedulePackageFilesIds() != null) ? request.getSchedulePackageFilesIds().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_PACKAGE_FILES, total);
            CompletableFuture.runAsync(
                    () -> bulkSchedulePackageFilesDeletion(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getSchedulePackageFilesResponse("bulk schedule package files delete job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<BulkIdsInfo> schedulePackageFilesIds = validateBulkIdsInfo(request.getSchedulePackageFilesIds());
        List<BulkIdsInfo> successList = new ArrayList<>();
        List<BulkIdsInfo> failedList = new ArrayList<>();

        processDeleteSchedulePackageFilesBatch(schedulePackageFilesIds, request, successList, failedList);

        log.info("<-- Deleted schedule package files and also audited successfully.....!");
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        }).toList(),
                failedList);
        return prepareSchedulePackageFilesResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "Schedule packageFiles deleted successfully");
    }

    private static SchedulePackageFilesResponse getSchedulePackageFilesResponse(String message, String inputRefId,
            BulkJobStatus bulkJobStatus) {
        SchedulePackageFilesResponse response = new SchedulePackageFilesResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    public void bulkSchedulePackageFilesDeletion(String jobId, SchedulePackageFilesDeleteRequest request) {
        log.info("--> SchedulePackageFilesService bulkSchedulePackageFilesDeletion() for jobId: {}", jobId);
        List<BulkIdsInfo> allSuccessList = new ArrayList<>();
        List<BulkIdsInfo> allFailedList = new ArrayList<>();
        try {
            List<BulkIdsInfo> schedulePackageFilesIds = validateBulkIdsInfo(request.getSchedulePackageFilesIds());
            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < schedulePackageFilesIds.size(); start += batchSize) {
                int end = Math.min(start + batchSize, schedulePackageFilesIds.size());
                List<BulkIdsInfo> batch = schedulePackageFilesIds.subList(start, end);

                List<BulkIdsInfo> batchSuccess = new ArrayList<>();
                List<BulkIdsInfo> batchFailed = new ArrayList<>();

                processDeleteSchedulePackageFilesBatch(batch, request, batchSuccess, batchFailed);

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
            log.error("Unexpected error in bulkSchedulePackageFilesDeletion for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- SchedulePackageFilesService bulkSchedulePackageFilesDeletion() finished for jobId: {}, success: {}, failed: {}",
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

    @SuppressWarnings({ "java:S3776", "java:S1141" })
    private void processDeleteSchedulePackageFilesBatch(List<BulkIdsInfo> batch,
            SchedulePackageFilesDeleteRequest request,
            List<BulkIdsInfo> batchSuccessList,
            List<BulkIdsInfo> batchFailedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<SchedulePackageFiles> entitiesToSoftDelete = new ArrayList<>();
        for (BulkIdsInfo info : batch) {
            if (info == null) {
                continue;
            }
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                batchFailedList.add(info);
                continue;
            }
            if (StringUtils.isBlank(info.getId())) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_PACKAGE_FILES_ID));
                batchFailedList.add(info);
                continue;
            }
            try {
                SchedulePackageFiles schedulePackageFiles = schedulePackageFilesRepository
                        .findByIdAndIsDeletedFalse(UUID.fromString(info.getId()))
                        .orElse(null);
                if (schedulePackageFiles == null) {
                    info.setFailedReason(messages.get(INVALID_SCHEDULE_PACKAGE_FILES_ID));
                    batchFailedList.add(info);
                } else {
                    checkAndValidateIfUserIsMerchant(schedulePackageFiles.getMerchantId(),
                            request.getApiInContext(), merchantDetailsRepository, messages);
                    entitiesToSoftDelete.add(schedulePackageFiles);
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
                    .map(schedulePackageFiles -> {
                        SchedulePackageFiles cloneSchedulePackageFiles = GTMSCommonUtils
                                .copyProperties(SchedulePackageFiles.class, schedulePackageFiles);
                        schedulePackageFiles.setIsDeleted(Boolean.TRUE);
                        schedulePackageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
                        schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                        String auditMessage = "Schedule packageFiles deleted successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneSchedulePackageFiles,
                                schedulePackageFiles);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, schedulePackageFiles.getId(),
                                request.getEventType(), request.getEventSubType(), auditMessage);
                    }).toList();
            schedulePackageFilesRepository.saveAll(entitiesToSoftDelete);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
    }

    public SchedulePackageFilesResponse fetchAllSchedulePackageFiles(PaginationRequest request) {
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(),
                merchantDetailsRepository, messages);
        log.info("--> Fetch all schedule package files....!");
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<SchedulePackageFiles> page;
        if (fetchedMerchantDetails != null) {
            page = schedulePackageFilesRepository.findAllByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId(),
                    pageable);
        } else {
            page = schedulePackageFilesRepository.findAllByIsDeletedFalse(pageable);
        }

        List<SchedulePackageFiles> sortedSchedulePackageFilesList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedSchedulePackageFilesList = page.getContent().stream()
                    .map(schedulePackageFiles -> {
                        schedulePackageFiles.setFilesDataList(
                                convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(),
                                        request.getApiInContext().getInputRefId()));
                        return schedulePackageFiles;
                    }).toList();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedSchedulePackageFilesList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedSchedulePackageFilesList = schedulePackageFilesRepository
                    .findAllByIsDeletedFalse()
                    .stream()
                    .filter(schedulePackageFiles -> fetchedMerchantDetails == null
                            || schedulePackageFiles.getMerchantId().equals(fetchedMerchantDetails.getId()))
                    .sorted(Comparator.comparing(SchedulePackageFiles::getUpdatedTs))
                    .map(schedulePackageFiles -> {
                        schedulePackageFiles.setFilesDataList(
                                convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(),
                                        request.getApiInContext().getInputRefId()));
                        return schedulePackageFiles;
                    })
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        log.info("<-- Fetched all schedule package files successfully....!");
        return prepareSchedulePackageFilesResponse(sortedSchedulePackageFilesList,
                request.getApiInContext().getInputRefId(), "All schedule package files", pageDetails);
    }

    public SchedulePackageFilesResponse fetchSchedulePackageFilesByStoreId(SchedulePackageFilesGetRequest request) {
        evaluate(request.getApiInContext());
        UUID storeId = request.getGtmsCommonRequest().getId();
        log.info("--> Started fetching schedule package files based on store id : {}", storeId);
        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<SchedulePackageFiles> page = schedulePackageFilesRepository.findAllByStoreIdAndIsDeletedFalse(storeId,
                pageable);
        List<SchedulePackageFiles> sortedSchedulePackageFilesList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedSchedulePackageFilesList = page.getContent().stream()
                    .map(schedulePackageFiles -> {
                        schedulePackageFiles.setFilesDataList(
                                convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(),
                                        request.getApiInContext().getInputRefId()));
                        return schedulePackageFiles;
                    }).toList();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedSchedulePackageFilesList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedSchedulePackageFilesList = schedulePackageFilesRepository
                    .findByStoreIdAndIsDeleted(storeId, Boolean.FALSE)
                    .orElse(Collections.emptyList())
                    .stream()
                    .sorted(Comparator.comparing(SchedulePackageFiles::getUpdatedTs))
                    .map(schedulePackageFiles -> {
                        schedulePackageFiles.setFilesDataList(
                                convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(),
                                        request.getApiInContext().getInputRefId()));
                        return schedulePackageFiles;
                    })
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        if (sortedSchedulePackageFilesList.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_FOUND,
                    messages.get(STORE_ASSOCIATED_SCHEDULE_PACKAGE_FILES_NOT_FOUND), new Throwable());
        }

        log.info("<-- Fetched all schedule package files based on store id successfully.....!");
        return prepareSchedulePackageFilesResponse(sortedSchedulePackageFilesList,
                request.getApiInContext().getInputRefId(), "Store associated schedule package files", pageDetails);
    }

    public SchedulePackageFilesResponse fetchSchedulePackageFilesForTerminal(
            SchedulePackageFilesForTerminalRequest request) {
        evaluate(request.getApiInContext());
        String serialNumber = request.getSerialNumber();
        log.info("--> Started fetching schedule package files for terminal based on serial number : {}", serialNumber);

        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(SchedulePackageFilesStatus.ACTIVE))
                .sorted(Comparator.comparing(SchedulePackageFiles::getUpdatedTs))
                .map(schedulePackageFiles -> {
                    schedulePackageFiles.setFilesDataList(
                            convertListOfFilesDataToFilesDataListObject(schedulePackageFiles.getListOfFilesData(),
                                    request.getApiInContext().getInputRefId()));
                    return schedulePackageFiles;
                })
                .toList()
                .reversed();

        if (schedulePackageFilesList.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND,
                    messages.get(ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND), new Throwable());
        } else {
            log.info("<-- Fetched all schedule package files for terminal based on serial number successfully.....!");
            return prepareSchedulePackageFilesResponse(schedulePackageFilesList,
                    request.getApiInContext().getInputRefId(),
                    "Serial number associated schedule package files files for terminal");
        }
    }

    public SchedulePackageFilesResponse updateSchedulePackageFilesAcknowledgement(CommonScheduleAckRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating schedule package files status based on the acknowledgement.....!");

        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        List<SchedulePackageFiles> schedulePackageFilesList = schedulePackageFilesRepository
                .findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(SchedulePackageFilesStatus.ACTIVE))
                .sorted(Comparator.comparing(SchedulePackageFiles::getUpdatedTs))
                .toList()
                .reversed();

        if (schedulePackageFilesList.isEmpty()) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND,
                    messages.get(ACTIVE_STATUS_SCHEDULE_PACKAGE_FILES_ARE_NOT_FOUND), new Throwable());
        } else {
            List<AuditDetails> auditDetailsList = schedulePackageFilesList
                    .stream()
                    .map(schedulePackageFiles -> {
                        SchedulePackageFiles cloneSchedulePackageFiles = GTMSCommonUtils
                                .copyProperties(SchedulePackageFiles.class, schedulePackageFiles);
                        schedulePackageFiles.setStatus(SchedulePackageFilesStatus.COMPLETED);
                        schedulePackageFiles.setUpdatedBy(GTMSCommonUtils.getUserName());
                        schedulePackageFiles.setUpdatedTs(Timestamp.from(Instant.now()));
                        SchedulePackageFiles updatedSchedulePackageFiles = schedulePackageFilesRepository
                                .save(schedulePackageFiles);
                        String auditMessage = "Schedule package files status updated successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneSchedulePackageFiles,
                                updatedSchedulePackageFiles);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, updatedSchedulePackageFiles.getId(),
                                request.getEventType(), request.getEventSubType(), auditMessage);
                    })
                    .toList();
            auditDetailsRepository.saveAll(auditDetailsList);

            log.info("<-- Schedule package file status updated and audited successfully....!");
            return prepareSchedulePackageFilesResponse(null, request.getApiInContext().getInputRefId(),
                    "Schedule package files status updated successfully");
        }

    }

}
