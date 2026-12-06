package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.model.Request;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.*;
import com.ina.gtms.model.CommonScheduleAckRequest;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.schedule.BulkIdsInfo;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.scheduledeviceactions.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

import static com.ina.gtms.enums.EventSubType.RE_SCHEDULE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.INVALID_STORE_ID;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT;
import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;
import static com.ina.gtms.utils.GTMSCommonUtils.*;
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
public class ScheduleDeviceActionsService extends CommonValidator<ScheduleDeviceActionsCreateRequest> {

    private final ScheduleDeviceActionsRepository scheduleDeviceActionsRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final BulkJobService bulkJobService;

    private final Executor bulkExecutor;

    public static final int BULK_JOB_THRESHOLD = 25;

    @Autowired
    public ScheduleDeviceActionsService(InaPayMessages messages,
            ScheduleDeviceActionsRepository scheduleDeviceActionsRepository,
            AuditDetailsRepository auditDetailsRepository,
            StoreDetailsRepository storeDetailsRepository,
            DeviceDetailsRepository deviceDetailsRepository,
            MerchantDetailsRepository merchantDetailsRepository,
            BulkJobService bulkJobService,
            @Qualifier("bulkExecutor") Executor bulkExecutor) {
        super(messages);
        this.scheduleDeviceActionsRepository = scheduleDeviceActionsRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public ScheduleDeviceActionsResponse addScheduleDeviceActions(ScheduleDeviceActionsCreateRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->Inside ScheduleDeviceActionsService addScheduleDeviceActions()");
        ScheduledDeviceActionsInfo sInfo = request.getScheduledDeviceActionsInfo();
        validateDates(sInfo.getStatus().name(), sInfo.getValidFrom(), sInfo.getValidUpTo(), request.getApiInContext(),
                messages);

        UUID merchantId = UUID.fromString(sInfo.getMerchantId());
        UUID storeId = UUID.fromString(sInfo.getStoreId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(merchantId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, false)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        if (!storeDetails.getMerchantId().equals(merchantId)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }

        int total = (sInfo.getSerialNumbersInfo() != null) ? sInfo.getSerialNumbersInfo().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_DEVICE_ACTIONS, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleDeviceActionsCreation(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleDeviceActionsResponse("bulk schedule device actions job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<ScheduleDeviceActions> persistedInfoList = new ArrayList<>();
        List<SerialNumbersInfo> failedReasonExistedList = new ArrayList<>();
        List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());
        processScheduleDeviceActionsBatch(serialNumbersInfo, sInfo, merchantId, storeId, request, persistedInfoList,
                failedReasonExistedList);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(persistedInfoList, failedReasonExistedList);
        log.info("<-- Inside ScheduleDeviceActionsService addScheduleDeviceActions()");
        return prepareScheduleDeviceActionsResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "schedule device actions Uploaded Successfully");
    }

    private static ScheduleDeviceActionsResponse getScheduleDeviceActionsResponse(String message, String inputRefId,
            BulkJobStatus bulkJobStatus) {
        ScheduleDeviceActionsResponse response = new ScheduleDeviceActionsResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    public void bulkScheduleDeviceActionsCreation(String jobId, ScheduleDeviceActionsCreateRequest request) {
        log.info("--> ScheduleDeviceActionsService bulkScheduleDeviceActionsCreation() for jobId: {}", jobId);
        List<ScheduleDeviceActions> createdList = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();
        try {
            ScheduledDeviceActionsInfo sInfo = request.getScheduledDeviceActionsInfo();
            UUID merchantId = UUID.fromString(sInfo.getMerchantId());
            UUID storeId = UUID.fromString(sInfo.getStoreId());
            List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());

            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < serialNumbersInfo.size(); start += batchSize) {
                int end = Math.min(start + batchSize, serialNumbersInfo.size());
                List<SerialNumbersInfo> batch = serialNumbersInfo.subList(start, end);

                List<ScheduleDeviceActions> batchCreated = new ArrayList<>();
                List<SerialNumbersInfo> batchFailed = new ArrayList<>();

                processScheduleDeviceActionsBatch(batch, sInfo, merchantId, storeId, request, batchCreated,
                        batchFailed);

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
            log.error("Unexpected error in bulkScheduleDeviceActionsCreation for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- ScheduleDeviceActionsService bulkScheduleDeviceActionsCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(createdList, failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processScheduleDeviceActionsBatch(List<SerialNumbersInfo> batch,
            ScheduledDeviceActionsInfo sInfo,
            UUID merchantId,
            UUID storeId,
            ScheduleDeviceActionsCreateRequest request,
            List<ScheduleDeviceActions> createdList,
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

        List<ScheduleDeviceActions> existingList = scheduleDeviceActionsRepository
                .findAllByMerchantIdAndStoreIdAndSerialNumberInAndIsDeletedFalse(merchantId, storeId, serialNumbers);
        Set<String> existingScheduledSerials = new HashSet<>();
        if (existingList != null && !existingList.isEmpty()) {
            for (ScheduleDeviceActions a : existingList) {
                if (a != null && a.getSerialNumber() != null) {
                    existingScheduledSerials.add(a.getSerialNumber());
                }
            }
        } else {
            for (String sn : serialNumbers) {
                List<ScheduleDeviceActions> actionsList = scheduleDeviceActionsRepository
                        .findAllByMerchantIdAndSerialNumber(merchantId, sn)
                        .orElse(Collections.emptyList())
                        .stream()
                        .filter(a -> !Boolean.TRUE.equals(a.getIsDeleted()) && storeId.equals(a.getStoreId()))
                        .toList();
                for (ScheduleDeviceActions a : actionsList) {
                    if (a != null && a.getSerialNumber() != null) {
                        existingScheduledSerials.add(a.getSerialNumber());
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
                info.setFailedReason(messages.get(DUPLICATE_SCHEDULE_DEVICE_ACTIONS_INFO));
                failedList.add(info);
            } else {
                eligibleToSave.add(info);
            }
        }

        if (eligibleToSave.isEmpty()) {
            return;
        }

        List<ScheduleDeviceActions> scheduleDeviceActionsList = eligibleToSave.stream()
                .map(serialNumberInfo -> prepareScheduledDeviceActionsDetails(serialNumberInfo, sInfo))
                .toList();

        List<ScheduleDeviceActions> persistedInfoList = scheduleDeviceActionsRepository
                .saveAll(scheduleDeviceActionsList);

        if (ScheduleStatus.ACTIVE.equals(sInfo.getStatus())) {
            List<String> fcmTokens = persistedInfoList.stream()
                    .map(p -> deviceMap.get(p.getSerialNumber()))
                    .filter(d -> d != null && StringUtils.isNotBlank(d.getFcmAccessToken()))
                    .map(DeviceDetails::getFcmAccessToken)
                    .toList();
            if (!fcmTokens.isEmpty()) {
                FcmSenderUtil.pushNotificationToPosAsync(fcmTokens, ScheduledFiles.DEVICE_ACTIONS.name());
            }
        }

        List<AuditDetails> auditDetailsList = persistedInfoList.stream()
                .map(scheduleDeviceActions -> prepareAuditDetails(scheduleDeviceActions, request))
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);

        createdList.addAll(persistedInfoList);
    }

    private ScheduleDeviceActionsResponse prepareScheduleDeviceActionsResponse(Object outputData, String inputRefId,
            String message) {
        return prepareScheduleDeviceActionsResponse(outputData, inputRefId, message, null);
    }

    private ScheduleDeviceActionsResponse prepareScheduleDeviceActionsResponse(Object outputData, String inputRefId,
            String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ScheduleDeviceActionsResponse scheduleDeviceActionsResponse = new ScheduleDeviceActionsResponse();
        scheduleDeviceActionsResponse.setApiOutContext(apiOutContext);
        scheduleDeviceActionsResponse.setOutputData(outputData);
        scheduleDeviceActionsResponse.setPageDetails(pageDetails);
        return scheduleDeviceActionsResponse;
    }

    private ScheduleDeviceActions prepareScheduledDeviceActionsDetails(SerialNumbersInfo serialNumbersInfo,
            ScheduledDeviceActionsInfo sInfo) {
        ScheduleDeviceActions details = GTMSCommonUtils.copyProperties(ScheduleDeviceActions.class, sInfo);
        details.setSerialNumber(serialNumbersInfo.getSerialNumber());
        details.setMerchantId(UUID.fromString(sInfo.getMerchantId()));
        details.setStoreId(UUID.fromString(sInfo.getStoreId()));
        details.setDeviceAction(sInfo.getDeviceAction());
        details.setStatus(sInfo.getStatus());
        details.setIsDeleted(Boolean.FALSE);
        details.setCreatedTs(Timestamp.from(Instant.now()));
        details.setUpdatedTs(Timestamp.from(Instant.now()));
        details.setCreatedBy(GTMSCommonUtils.getUserName());
        details.setUpdatedBy(GTMSCommonUtils.getUserName());
        return details;
    }

    private AuditDetails prepareAuditDetails(ScheduleDeviceActions scheduleDeviceActions,
            ScheduleDeviceActionsCreateRequest request) {
        String auditMessage = "schedule device actions Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(scheduleDeviceActions);
        return GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleDeviceActions.getId(), request.getEventType(),
                request.getEventSubType(), auditMessage);
    }

    @Override
    public void evaluate(ScheduleDeviceActionsCreateRequest scheduleDeviceActionsCreateRequest)
            throws CommonValidationException {
        //
    }

    public ScheduleDeviceActionsResponse fetchScheduleDeviceActionsById(ScheduleDeviceActionsGetRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduleDeviceActionsService fetchScheduleDeviceActionsById()");
        UUID scheduleDeviceActionsId = request.getGtmsCommonRequest().getId();
        ScheduleDeviceActions scheduleDeviceActions = scheduleDeviceActionsRepository
                .findByIdAndIsDeletedFalse(scheduleDeviceActionsId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_DEVICE_ACTIONS_ID, messages.get(INVALID_SCHEDULE_DEVICE_ACTIONS_ID),
                        new Throwable()));

        log.info("<-- Inside ScheduleDeviceActionsService fetchScheduleDeviceActionsById()");

        return prepareScheduleDeviceActionsResponse(scheduleDeviceActions, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ScheduleDeviceActionsResponse updateScheduleDeviceActions(ScheduleDeviceActionsUpdateRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating schedule device actions info.....!");
        UUID scheduleDeviceActionsId = request.getGtmsCommonRequest().getId();

        ScheduleDeviceActions scheduleDeviceActions = scheduleDeviceActionsRepository
                .findByIdAndIsDeletedFalse(scheduleDeviceActionsId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_DEVICE_ACTIONS_ID, messages.get(INVALID_SCHEDULE_DEVICE_ACTIONS_ID),
                        new Throwable()));

        checkAndValidateIfUserIsMerchant(scheduleDeviceActions.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        validateDates(request.getStatus().name(), request.getValidFrom(), request.getValidUpTo(),
                request.getApiInContext(), messages);

        ScheduleDeviceActions cloneScheduleRkiKeys = GTMSCommonUtils.copyProperties(ScheduleDeviceActions.class,
                scheduleDeviceActions);

        if (scheduleDeviceActions.getDeviceAction().equals(request.getDeviceAction())
                && !request.getEventSubType().equals(RE_SCHEDULE)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_SCHEDULE_DEVICE_ACTIONS, messages.get(NO_CHANGE_IN_SCHEDULE_DEVICE_ACTIONS),
                    new Throwable());
        } else {
            scheduleDeviceActions.setDeviceAction(request.getDeviceAction());
            scheduleDeviceActions.setValidFrom(request.getValidFrom());
            scheduleDeviceActions.setValidUpTo(request.getValidUpTo());
            scheduleDeviceActions.setStatus(request.getStatus());
            scheduleDeviceActions.setUpdatedBy(GTMSCommonUtils.getUserName());
            scheduleDeviceActions.setUpdatedTs(Timestamp.from(Instant.now()));
            ScheduleDeviceActions updatedScheduleDeviceActions = scheduleDeviceActionsRepository
                    .save(scheduleDeviceActions);
            if (scheduleDeviceActions.getStatus().equals(ScheduleStatus.ACTIVE)) {
                DeviceDetails deviceDetails = deviceDetailsRepository
                        .findBySerialNumberAndIsDeleted(scheduleDeviceActions.getSerialNumber(), false);
                if (deviceDetails.getFcmAccessToken() != null) {
                    pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.DEVICE_ACTIONS.name());
                }
            }
            String auditMessage = "Schedule device actions updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleRkiKeys, updatedScheduleDeviceActions);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset,
                    updatedScheduleDeviceActions.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Updated schedule device actions and also audited successfully.....!");

            return prepareScheduleDeviceActionsResponse(updatedScheduleDeviceActions,
                    request.getApiInContext().getInputRefId(), auditMessage);
        }
    }

    public ScheduleDeviceActionsResponse deleteScheduleDeviceActions(ScheduleDeviceActionsDeleteRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduleDeviceActionsService deleteScheduleDeviceActions()");
        int total = (request.getScheduledDeviceActionsIds() != null) ? request.getScheduledDeviceActionsIds().size()
                : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_DEVICE_ACTIONS, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleDeviceActionsDeletion(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleDeviceActionsResponse("bulk schedule device actions delete job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<BulkIdsInfo> scheduleDeviceActionsIds = validateBulkIdsInfo(request.getScheduledDeviceActionsIds());
        List<BulkIdsInfo> successList = new ArrayList<>();
        List<BulkIdsInfo> failedList = new ArrayList<>();

        processDeleteScheduleDeviceActionsBatch(scheduleDeviceActionsIds, request, successList, failedList);

        log.info("<-- Inside ScheduleDeviceActionsService deleteScheduleDeviceActions()");
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        }).toList(),
                failedList);
        return prepareScheduleDeviceActionsResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(),
                "ScheduleDeviceActions Deleted Successfully");

    }

    public void bulkScheduleDeviceActionsDeletion(String jobId, ScheduleDeviceActionsDeleteRequest request) {
        log.info("--> ScheduleDeviceActionsService bulkScheduleDeviceActionsDeletion() for jobId: {}", jobId);
        List<BulkIdsInfo> allSuccessList = new ArrayList<>();
        List<BulkIdsInfo> allFailedList = new ArrayList<>();
        try {
            List<BulkIdsInfo> scheduleDeviceActionsIds = validateBulkIdsInfo(request.getScheduledDeviceActionsIds());
            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < scheduleDeviceActionsIds.size(); start += batchSize) {
                int end = Math.min(start + batchSize, scheduleDeviceActionsIds.size());
                List<BulkIdsInfo> batch = scheduleDeviceActionsIds.subList(start, end);

                List<BulkIdsInfo> batchSuccess = new ArrayList<>();
                List<BulkIdsInfo> batchFailed = new ArrayList<>();

                processDeleteScheduleDeviceActionsBatch(batch, request, batchSuccess, batchFailed);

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
            log.error("Unexpected error in bulkScheduleDeviceActionsDeletion for jobId {}: ", jobId, e);
        } finally {
            log.info(
                    "<-- ScheduleDeviceActionsService bulkScheduleDeviceActionsDeletion() finished for jobId: {}, success: {}, failed: {}",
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
    private void processDeleteScheduleDeviceActionsBatch(List<BulkIdsInfo> batch,
            ScheduleDeviceActionsDeleteRequest request,
            List<BulkIdsInfo> batchSuccessList,
            List<BulkIdsInfo> batchFailedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<ScheduleDeviceActions> entitiesToSoftDelete = new ArrayList<>();
        for (BulkIdsInfo info : batch) {
            if (info == null) {
                continue;
            }
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                batchFailedList.add(info);
                continue;
            }
            if (StringUtils.isBlank(info.getId())) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_RKI_ID));
                batchFailedList.add(info);
                continue;
            }
            try {
                ScheduleDeviceActions scheduleDeviceActions = scheduleDeviceActionsRepository
                        .findByIdAndIsDeletedFalse(UUID.fromString(info.getId()))
                        .orElse(null);
                if (scheduleDeviceActions == null) {
                    info.setFailedReason(messages.get(INVALID_SCHEDULE_RKI_ID));
                    batchFailedList.add(info);
                } else {
                    checkAndValidateIfUserIsMerchant(scheduleDeviceActions.getMerchantId(), request.getApiInContext(),
                            merchantDetailsRepository, messages);
                    entitiesToSoftDelete.add(scheduleDeviceActions);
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
                    .map(scheduleDeviceActions -> {
                        ScheduleDeviceActions cloneScheduleDeviceActions = GTMSCommonUtils
                                .copyProperties(ScheduleDeviceActions.class, scheduleDeviceActions);
                        scheduleDeviceActions.setIsDeleted(Boolean.TRUE);
                        scheduleDeviceActions.setUpdatedBy(GTMSCommonUtils.getUserName());
                        scheduleDeviceActions.setUpdatedTs(Timestamp.from(Instant.now()));
                        String auditMessage = "Schedule device actions Deleted Successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleDeviceActions,
                                scheduleDeviceActions);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, scheduleDeviceActions.getId(),
                                request.getEventType(), request.getEventSubType(), auditMessage);
                    }).toList();
            scheduleDeviceActionsRepository.saveAll(entitiesToSoftDelete);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
    }

    public ScheduleDeviceActionsResponse fetchAllScheduleDeviceActions(PaginationRequest request) {
        log.info("--> Inside ScheduleDeviceActionsService fetchAllScheduleDeviceActions()");
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleDeviceActions> page;
        if (fetchedMerchantDetails != null) {
            page = scheduleDeviceActionsRepository.findAllByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId(),
                    pageable);
        } else {
            page = scheduleDeviceActionsRepository.findAllByIsDeletedFalse(pageable);
        }

        List<ScheduleDeviceActions> sortedAllScheduleDeviceActions;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedAllScheduleDeviceActions = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedAllScheduleDeviceActions = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedAllScheduleDeviceActions = scheduleDeviceActionsRepository
                    .findAll()
                    .stream()
                    .filter(scheduleDeviceActions -> !scheduleDeviceActions.getIsDeleted())
                    .filter(scheduleDeviceActions -> fetchedMerchantDetails == null
                            || scheduleDeviceActions.getMerchantId().equals(fetchedMerchantDetails.getId()))
                    .sorted(Comparator.comparing(ScheduleDeviceActions::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        log.info("<-- Inside ScheduleDeviceActionsService fetchAllScheduleDeviceActions()");
        return prepareScheduleDeviceActionsResponse(sortedAllScheduleDeviceActions,
                request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleDeviceActionsResponse fetchScheduleDeviceActionsByStoreId(ScheduleDeviceActionsGetRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduleDeviceActionsService fetchScheduleDeviceActionsByStoreId()");
        UUID storeId = request.getGtmsCommonRequest().getId();

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId, Boolean.FALSE)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(),
                merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleDeviceActions> page = scheduleDeviceActionsRepository.findAllByStoreIdAndIsDeletedFalse(storeId,
                pageable);
        List<ScheduleDeviceActions> scheduleDeviceActionsList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            scheduleDeviceActionsList = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            scheduleDeviceActionsList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            scheduleDeviceActionsList = scheduleDeviceActionsRepository
                    .findByStoreId(storeId)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(paramRes -> !paramRes.getIsDeleted())
                    .sorted(Comparator.comparing(ScheduleDeviceActions::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }

        if (scheduleDeviceActionsList.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_SCHEDULE_DEVICE_ACTIONS_NOT_FOUND,
                    messages.get(STORE_ASSOCIATED_SCHEDULE_DEVICE_ACTIONS_NOT_FOUND), new Throwable());
        }

        log.info("<-- Inside ScheduleDeviceActionsService fetchScheduleDeviceActionsByStoreId()");
        return prepareScheduleDeviceActionsResponse(scheduleDeviceActionsList,
                request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleDeviceActionsResponse updateScheduleDeviceActionsAcknowledgement(CommonScheduleAckRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduleDeviceActionsService updateScheduleDeviceActionsAcknowledgement()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber,
                Boolean.FALSE);
        if (isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        ScheduleDeviceActions scheduleDeviceActions = scheduleDeviceActionsRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(ScheduleStatus.ACTIVE))
                .sorted(Comparator.comparing(ScheduleDeviceActions::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElse(null);

        if (scheduleDeviceActions == null) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_DEVICE_ACTIONS_ARE_NOT_FOUND,
                    messages.get(ACTIVE_STATUS_SCHEDULE_DEVICE_ACTIONS_ARE_NOT_FOUND), new Throwable());
        }
        ScheduleDeviceActions cloneScheduleDeviceActions = GTMSCommonUtils.copyProperties(ScheduleDeviceActions.class,
                scheduleDeviceActions);
        scheduleDeviceActions.setStatus(ScheduleStatus.COMPLETED);
        scheduleDeviceActions.setUpdatedBy(GTMSCommonUtils.getUserName());
        scheduleDeviceActions.setUpdatedTs(Timestamp.from(Instant.now()));
        ScheduleDeviceActions updatedScheduleDeviceActions = scheduleDeviceActionsRepository
                .save(scheduleDeviceActions);
        String auditMessage = "Serial Number Status Updated successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneScheduleDeviceActions, updatedScheduleDeviceActions);
        AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleDeviceActions.getId(),
                request.getEventType(), request.getEventSubType(), auditMessage);
        auditDetailsRepository.save(auditDetails);
        log.info("<-- Schedule device actions status updated and audited successfully....!");

        return prepareScheduleDeviceActionsResponse(auditMessage, request.getApiInContext().getInputRefId(),
                messages.get(AppErrorConstants.SUCCESS_CODE));
    }
}
