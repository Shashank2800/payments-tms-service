package com.ina.gtms.service;

import com.ina.common.constants.AppErrorConstants;
import com.ina.common.exception.CommonValidationException;
import com.ina.common.model.ApiOutContext;
import com.ina.common.response.message.InaPayMessages;
import com.ina.common.validator.CommonValidator;
import com.ina.gtms.bulkjob.enums.BulkJobType;
import com.ina.gtms.bulkjob.model.BulkJobStatus;
import com.ina.gtms.bulkjob.service.BulkJobService;
import com.ina.gtms.entity.*;
import com.ina.gtms.enums.*;
import com.ina.gtms.model.audit.Changeset;
import com.ina.gtms.model.bulkupdates.BulkCommonResponse;
import com.ina.gtms.model.common.PageDetails;
import com.ina.gtms.model.common.PaginationRequest;
import com.ina.gtms.model.schedule.*;
import com.ina.gtms.model.scheduleconfigfiles.SerialNumbersInfo;
import com.ina.gtms.model.schedulerki.*;
import com.ina.gtms.repository.*;
import com.ina.gtms.utils.GTMSCommonUtils;
import com.ina.gtms.utils.PaginationUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

import static com.ina.gtms.enums.EventSubType.RE_SCHEDULE;
import static com.ina.gtms.exception.GTMSAppErrorMessageConstants.*;
import static com.ina.gtms.utils.FcmSenderUtil.pushNotificationToPos;
import static com.ina.gtms.utils.GTMSCommonUtils.*;
import static java.util.Objects.isNull;

@Slf4j
@Service
public class ScheduleRkiMngService extends CommonValidator<CreateScheduledRkiRequest> {

    private final ScheduledRkiKeysRepository scheduledRkiKeysRepository;

    private final AuditDetailsRepository auditDetailsRepository;

    private final StoreDetailsRepository storeDetailsRepository;

    private final DeviceDetailsRepository deviceDetailsRepository;

    private final MerchantDetailsRepository merchantDetailsRepository;

    private final RkiKeysActionStatusRepository keysActionStatusRepository;

    private final BulkJobService bulkJobService;

    private final Executor bulkExecutor;

    public static final int BULK_JOB_THRESHOLD = 25;

    @Autowired
    protected ScheduleRkiMngService(InaPayMessages messages,
                                    ScheduledRkiKeysRepository scheduledRkiKeysRepository,
                                    AuditDetailsRepository auditDetailsRepository,
                                    StoreDetailsRepository storeDetailsRepository,
                                    DeviceDetailsRepository deviceDetailsRepository,
                                    MerchantDetailsRepository merchantDetailsRepository,
                                    RkiKeysActionStatusRepository keysActionStatusRepository,
                                    BulkJobService bulkJobService,
                                    @Qualifier("bulkExecutor") Executor bulkExecutor) {
        super(messages);
        this.scheduledRkiKeysRepository = scheduledRkiKeysRepository;
        this.auditDetailsRepository = auditDetailsRepository;
        this.storeDetailsRepository = storeDetailsRepository;
        this.deviceDetailsRepository = deviceDetailsRepository;
        this.merchantDetailsRepository = merchantDetailsRepository;
        this.keysActionStatusRepository = keysActionStatusRepository;
        this.bulkJobService = bulkJobService;
        this.bulkExecutor = bulkExecutor;
    }

    public ScheduleRkiResponse createScheduleRkiInfo(CreateScheduledRkiRequest request) {
        evaluate(request.getApiInContext());
        log.info("-->Inside ScheduledRkiMngService createSchedule()");
        ScheduledRKIInfo sInfo = request.getScheduledRKIInfo();
        validateDates(sInfo.getStatus().name(), sInfo.getValidFrom(), sInfo.getValidUpTo(), request.getApiInContext(), messages);

        UUID merchantId = UUID.fromString(sInfo.getMerchantId());
        UUID storeId = UUID.fromString(sInfo.getStoreId());
        checkAndValidateIfUserIsMerchant(merchantId, request.getApiInContext(), merchantDetailsRepository, messages);
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(merchantId,false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        if(merchantDetails.getCurrentRkiCount() <= 0) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MAX_RKI_COUNT_LIMIT_REACHED, messages.get(MAX_RKI_COUNT_LIMIT_REACHED), new Throwable());
        }

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId,false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        if(!storeDetails.getMerchantId().equals(merchantId)){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(), STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT,
                    messages.get(STORE_IS_NOT_ASSOCIATED_WITH_MERCHANT), new Throwable());
        }

        int total = (sInfo.getSerialNumbersInfo() != null) ? sInfo.getSerialNumbersInfo().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_RKI, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleRkiCreation(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleRkiResponse("bulk schedule rki job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<ScheduleRkiKeys> persistedInfoList = new ArrayList<>();
        List<SerialNumbersInfo> failedReasonExistedList = new ArrayList<>();
        List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());
        processScheduleRkiBatch(serialNumbersInfo, sInfo, merchantId, storeId, request, persistedInfoList, failedReasonExistedList);

        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(persistedInfoList, failedReasonExistedList);
        log.info("<-- Inside ScheduledRKiService createSchedule()");
        return prepareScheduleRkiResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(), "schedule Rki Uploaded Successfully");
    }

    public void bulkScheduleRkiCreation(String jobId, CreateScheduledRkiRequest request) {
        log.info("--> ScheduleRkiMngService bulkScheduleRkiCreation() for jobId: {}", jobId);
        List<ScheduleRkiKeys> createdList = new ArrayList<>();
        List<SerialNumbersInfo> failedList = new ArrayList<>();
        try {
            ScheduledRKIInfo sInfo = request.getScheduledRKIInfo();
            UUID merchantId = UUID.fromString(sInfo.getMerchantId());
            UUID storeId = UUID.fromString(sInfo.getStoreId());
            List<SerialNumbersInfo> serialNumbersInfo = validateSerialNumbersInfo(sInfo.getSerialNumbersInfo());

            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < serialNumbersInfo.size(); start += batchSize) {
                int end = Math.min(start + batchSize, serialNumbersInfo.size());
                List<SerialNumbersInfo> batch = serialNumbersInfo.subList(start, end);

                List<ScheduleRkiKeys> batchCreated = new ArrayList<>();
                List<SerialNumbersInfo> batchFailed = new ArrayList<>();

                processScheduleRkiBatch(batch, sInfo, merchantId, storeId, request, batchCreated, batchFailed);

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
            log.error("Unexpected error in bulkScheduleRkiCreation for jobId {}: ", jobId, e);
        } finally {
            log.info("<-- ScheduleRkiMngService bulkScheduleRkiCreation() finished for jobId: {}, success: {}, failed: {}",
                    jobId, createdList.size(), failedList.size());
            BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(createdList, failedList);
            bulkJobService.markCompleted(jobId, bulkCommonResponse);
        }
    }

    private void processScheduleRkiBatch(List<SerialNumbersInfo> batch,
                                         ScheduledRKIInfo sInfo,
                                         UUID merchantId,
                                         UUID storeId,
                                         CreateScheduledRkiRequest request,
                                         List<ScheduleRkiKeys> createdList,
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

        List<SerialNumbersInfo> eligibleToSave = new ArrayList<>();
        for (SerialNumbersInfo info : pendingValidation) {
            DeviceDetails device = deviceMap.get(info.getSerialNumber());
            if (device == null) {
                info.setFailedReason(messages.get(INVALID_DEVICE));
                failedList.add(info);
            } else if (StatusType.BLOCK.equals(device.getStatus())) {
                info.setFailedReason(messages.get(DEVICE_BLOCKED));
                failedList.add(info);
            } else {
                List<ScheduleRkiKeys> paramsList = scheduledRkiKeysRepository
                        .findAllByMerchantIdAndSerialNumber(merchantId, info.getSerialNumber())
                        .orElse(Collections.emptyList())
                        .stream()
                        .filter(params -> !params.getIsDeleted())
                        .filter(param -> param.getStoreId().equals(storeId))
                        .toList();
                if (!paramsList.isEmpty()) {
                    info.setFailedReason(messages.get(DUPLICATE_SCHEDULE_RKI_INFO));
                    failedList.add(info);
                } else {
                    eligibleToSave.add(info);
                }
            }
        }

        if (eligibleToSave.isEmpty()) {
            return;
        }

        List<ScheduleRkiKeys> rkiKeys = eligibleToSave.stream()
                .map(serialNumberInfo -> prepareScheduleRkiDetails(serialNumberInfo, sInfo))
                .toList();

        List<ScheduleRkiKeys> persistedInfoList = scheduledRkiKeysRepository.saveAll(rkiKeys);

        if (ScheduleStatus.ACTIVE.equals(sInfo.getStatus())) {
            persistedInfoList.forEach(scheduledRkiDetails -> {
                DeviceDetails d = deviceMap.get(scheduledRkiDetails.getSerialNumber());
                if (d == null) {
                    d = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduledRkiDetails.getSerialNumber(), false);
                }
                if (d != null && d.getFcmAccessToken() != null) {
                    pushNotificationToPos(d.getFcmAccessToken(), ScheduledFiles.RKI_KEYS.name());
                }
            });
        }

        List<AuditDetails> auditDetailsList = persistedInfoList.stream()
                .map(scheduleRkiKeys -> prepareAuditDetails(scheduleRkiKeys, request))
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);

        createdList.addAll(persistedInfoList);
    }

    private AuditDetails prepareAuditDetails(ScheduleRkiKeys scheduleRkiKeys,CreateScheduledRkiRequest request) {
        String auditMessage = "schedule rki keys Created Successfully";
        Changeset changeSet = GTMSCommonUtils.getChangeSet(scheduleRkiKeys);
        return GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleRkiKeys.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
    }

    private ScheduleRkiKeys prepareScheduleRkiDetails(SerialNumbersInfo serialNumbersInfo, ScheduledRKIInfo sInfo) {
        ScheduleRkiKeys details = GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, sInfo);
        details.setSerialNumber(serialNumbersInfo.getSerialNumber());
        details.setMerchantId(UUID.fromString(sInfo.getMerchantId()));
        details.setStoreId(UUID.fromString(sInfo.getStoreId()));
        details.setRkiActionType(sInfo.getRkiActionType());
        details.setStatus(sInfo.getStatus());
        details.setIsDeleted(Boolean.FALSE);
        details.setCreatedTs(Timestamp.from(Instant.now()));
        details.setUpdatedTs(Timestamp.from(Instant.now()));
        details.setCreatedBy(GTMSCommonUtils.getUserName());
        details.setUpdatedBy(GTMSCommonUtils.getUserName());
        return details;
    }

    private static ScheduleRkiResponse getScheduleRkiResponse(String message, String inputRefId, BulkJobStatus bulkJobStatus) {
        ScheduleRkiResponse response = new ScheduleRkiResponse();
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());
        response.setApiOutContext(apiOutContext);
        response.setBulkJobStatus(bulkJobStatus);
        return response;
    }

    private ScheduleRkiResponse prepareScheduleRkiResponse(Object persistedInfo, String inputRefId, String message) {
        return prepareScheduleRkiResponse(persistedInfo, inputRefId, message, null);
    }

    private ScheduleRkiResponse prepareScheduleRkiResponse(Object persistedInfo, String inputRefId, String message, PageDetails pageDetails) {
        ApiOutContext apiOutContext = new ApiOutContext();
        apiOutContext.setMessage(message);
        apiOutContext.setOutputRefId(inputRefId);
        apiOutContext.setCode(AppErrorConstants.SUCCESS_CODE);
        apiOutContext.setTimeStamp(GTMSCommonUtils.getTimesAndZone());

        ScheduleRkiResponse scheduleRkiResponse = new ScheduleRkiResponse();
        scheduleRkiResponse.setApiOutContext(apiOutContext);
        scheduleRkiResponse.setOutputData(persistedInfo);
        scheduleRkiResponse.setPageDetails(pageDetails);
        return scheduleRkiResponse;
    }

    public ScheduleRkiResponse updateScheduleRkiInfo(UpdateScheduledRkiRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Initiate updating schedule rki info.....!");
        UUID scheduleRkiKeysId = request.getGtmsCommonRequest().getId();

        ScheduleRkiKeys scheduleRkiKeys = scheduledRkiKeysRepository
                .findByIdAndIsDeletedFalse(scheduleRkiKeysId)
                .orElseThrow(() ->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_SCHEDULE_RKI_ID, messages.get(INVALID_SCHEDULE_RKI_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(scheduleRkiKeys.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        validateDates(request.getStatus().name(), request.getValidFrom(), request.getValidUpTo(), request.getApiInContext(), messages);
        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(scheduleRkiKeys.getMerchantId(),false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        if(merchantDetails.getCurrentRkiCount() <= 0) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MAX_RKI_COUNT_LIMIT_REACHED, messages.get(MAX_RKI_COUNT_LIMIT_REACHED), new Throwable());
        }
        ScheduleRkiKeys cloneScheduleRkiKeys = GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, scheduleRkiKeys);
        if (scheduleRkiKeys.getRkiActionType().equals(request.getRkiActionType()) && !request.getEventSubType().equals(RE_SCHEDULE)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    NO_CHANGE_IN_SCHEDULE_RKI, messages.get(NO_CHANGE_IN_SCHEDULE_RKI), new Throwable());
        }
        else {
            scheduleRkiKeys.setRkiActionType(request.getRkiActionType());
            scheduleRkiKeys.setValidFrom(request.getValidFrom());
            scheduleRkiKeys.setValidUpTo(request.getValidUpTo());
            scheduleRkiKeys.setStatus(request.getStatus());
            scheduleRkiKeys.setUpdatedBy(GTMSCommonUtils.getUserName());
            scheduleRkiKeys.setUpdatedTs(Timestamp.from(Instant.now()));
            ScheduleRkiKeys updatedScheduleRkiKeys = scheduledRkiKeysRepository.save(scheduleRkiKeys);
            if (scheduleRkiKeys.getStatus().equals(ScheduleStatus.ACTIVE)) {
                DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(scheduleRkiKeys.getSerialNumber(), false);
                if (deviceDetails.getFcmAccessToken() != null) {
                    pushNotificationToPos(deviceDetails.getFcmAccessToken(), ScheduledFiles.RKI_KEYS.name());
                }
            }
            String auditMessage = "Schedule rki keys updated successfully";
            log.info(auditMessage);
            Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleRkiKeys, updatedScheduleRkiKeys);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeset, updatedScheduleRkiKeys.getId(),
                    request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Updated schedule rki keys and also audited successfully.....!");

            return prepareScheduleRkiResponse(updatedScheduleRkiKeys, request.getApiInContext().getInputRefId(), auditMessage);
        }
    }

    public ScheduleRkiResponse deleteScheduleRki(DeleteScheduledRkiRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledRkiMngService deleteScheduleRki()");
        int total = (request.getScheduledRkiIds() != null) ? request.getScheduledRkiIds().size() : 0;
        if (total > BULK_JOB_THRESHOLD) {
            BulkJobStatus bulkJobStatus = bulkJobService.createJob(BulkJobType.SCHEDULE_RKI, total);
            CompletableFuture.runAsync(
                    () -> bulkScheduleRkiDeletion(bulkJobStatus.getJobId(), request),
                    new DelegatingSecurityContextExecutor(bulkExecutor, SecurityContextHolder.getContext()));
            return getScheduleRkiResponse("bulk schedule rki delete job created.",
                    request.getApiInContext() != null ? request.getApiInContext().getInputRefId() : "", bulkJobStatus);
        }

        List<BulkIdsInfo> scheduledRkiIds = validateBulkIdsInfo(request.getScheduledRkiIds());
        List<BulkIdsInfo> successList = new ArrayList<>();
        List<BulkIdsInfo> failedList = new ArrayList<>();

        processDeleteScheduleRkiBatch(scheduledRkiIds, request, successList, failedList);

        log.info("<-- Inside ScheduledRkiMngService deleteScheduleRki()");
        BulkCommonResponse bulkCommonResponse = new BulkCommonResponse(
                successList.stream()
                        .map(info -> {
                            info.setFailedReason(null);
                            return info;
                        }).toList(),
                failedList
        );
        return prepareScheduleRkiResponse(bulkCommonResponse, request.getApiInContext().getInputRefId(), "ScheduledRki Deleted Successfully");
    }

    public void bulkScheduleRkiDeletion(String jobId, DeleteScheduledRkiRequest request) {
        log.info("--> ScheduleRkiMngService bulkScheduleRkiDeletion() for jobId: {}", jobId);
        List<BulkIdsInfo> allSuccessList = new ArrayList<>();
        List<BulkIdsInfo> allFailedList = new ArrayList<>();
        try {
            List<BulkIdsInfo> scheduledRkiIds = validateBulkIdsInfo(request.getScheduledRkiIds());
            int batchSize = BULK_JOB_THRESHOLD;
            for (int start = 0; start < scheduledRkiIds.size(); start += batchSize) {
                int end = Math.min(start + batchSize, scheduledRkiIds.size());
                List<BulkIdsInfo> batch = scheduledRkiIds.subList(start, end);

                List<BulkIdsInfo> batchSuccess = new ArrayList<>();
                List<BulkIdsInfo> batchFailed = new ArrayList<>();

                processDeleteScheduleRkiBatch(batch, request, batchSuccess, batchFailed);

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
            log.error("Unexpected error in bulkScheduleRkiDeletion for jobId {}: ", jobId, e);
        } finally {
            log.info("<-- ScheduleRkiMngService bulkScheduleRkiDeletion() finished for jobId: {}, success: {}, failed: {}",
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

    private void processDeleteScheduleRkiBatch(List<BulkIdsInfo> batch,
                                               DeleteScheduledRkiRequest request,
                                               List<BulkIdsInfo> successList,
                                               List<BulkIdsInfo> failedList) {
        if (batch == null || batch.isEmpty()) {
            return;
        }

        List<ScheduleRkiKeys> toDeleteList = new ArrayList<>();
        for (BulkIdsInfo info : batch) {
            if (info == null) {
                continue;
            }
            if (StringUtils.isNotBlank(info.getFailedReason())) {
                failedList.add(info);
                continue;
            }
            if (StringUtils.isBlank(info.getId())) {
                info.setFailedReason(messages.get(INVALID_SCHEDULE_RKI_ID));
                failedList.add(info);
                continue;
            }
            try {
                UUID id = UUID.fromString(info.getId());
                ScheduleRkiKeys scheduledRkiDetails = scheduledRkiKeysRepository
                        .findByIdAndIsDeletedFalse(id)
                        .orElse(null);
                if (scheduledRkiDetails == null) {
                    info.setFailedReason(messages.get(INVALID_SCHEDULE_RKI_ID));
                    failedList.add(info);
                } else {
                    checkAndValidateIfUserIsMerchant(scheduledRkiDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
                    toDeleteList.add(scheduledRkiDetails);
                    successList.add(info);
                }
            } catch (Exception exception) {
                info.setFailedReason(exception.getMessage());
                failedList.add(info);
            }
        }

        if (!toDeleteList.isEmpty()) {
            List<AuditDetails> auditDetailsList = toDeleteList.stream()
                    .map(scheduledRkiDetails -> {
                        ScheduleRkiKeys cloneScheduleRki = GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, scheduledRkiDetails);
                        scheduledRkiDetails.setIsDeleted(Boolean.TRUE);
                        scheduledRkiDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
                        scheduledRkiDetails.setUpdatedTs(Timestamp.from(Instant.now()));
                        String auditMessage = "ScheduledRki Deleted Successfully";
                        log.info(auditMessage);
                        Changeset changeset = GTMSCommonUtils.getChangeSet(cloneScheduleRki, scheduledRkiDetails);
                        return GTMSCommonUtils.prepareAuditDetails(changeset, scheduledRkiDetails.getId(),
                                request.getEventType(), request.getEventSubType(), auditMessage);
                    }).toList();
            scheduledRkiKeysRepository.saveAll(toDeleteList);
            auditDetailsRepository.saveAll(auditDetailsList);
        }
    }

    public ScheduleRkiResponse selectScheduleRki(GetScheduledRKIRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledRkiMngService getScheduleRki()");
        UUID scheduleRkiId = request.getGtmsCommonRequest().getId();
        ScheduleRkiKeys scheduledRkiDetails = scheduledRkiKeysRepository
                .findByIdAndIsDeletedFalse(scheduleRkiId)
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        INVALID_SCHEDULE_RKI_ID, messages.get(INVALID_SCHEDULE_RKI_ID), new Throwable()));

        log.info("<-- Inside ScheduledRkiMngService getScheduleRki()");

        return prepareScheduleRkiResponse(scheduledRkiDetails, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public ScheduleRkiResponse fetchBySerialNumber(GetBySerialNumberRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledRkiMngService fetchBySerialNumber()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        checkAndValidateIfUserIsMerchant(deviceDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        ScheduleRkiKeys scheduleRkiKeys = scheduledRkiKeysRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .sorted(Comparator.comparing(ScheduleRkiKeys::getUpdatedTs))
                .toList()
                .reversed()
                .stream()
                .findFirst()
                .orElseThrow(() -> new CommonValidationException(request.getApiInContext().getInputRefId(),
                        ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND, messages.get(ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND), new Throwable())
                );
        log.info("<-- Inside ScheduledRkiMngService fetchBySerialNumber()");
        return prepareScheduleRkiResponse(scheduleRkiKeys, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));

    }

    public ScheduleRkiResponse getAllStoreRelatedRkiKeys(GetStoreAssociatedScheduledRKIRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledRkiMngService getAllStoreRelatedRkis()");
        UUID storeId = request.getGtmsCommonRequest().getId();

        StoreDetails storeDetails = storeDetailsRepository.findByIdAndIsDeleted(storeId,Boolean.FALSE)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_STORE_ID, messages.get(INVALID_STORE_ID), new Throwable()));

        checkAndValidateIfUserIsMerchant(storeDetails.getMerchantId(), request.getApiInContext(), merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleRkiKeys> page = scheduledRkiKeysRepository.findAllByStoreIdAndIsDeletedFalse(storeId, pageable);
        List<ScheduleRkiKeys> storeAssociatedRki;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            storeAssociatedRki = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            storeAssociatedRki = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            storeAssociatedRki = scheduledRkiKeysRepository
                    .findByStoreId(storeId)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(paramRes -> !paramRes.getIsDeleted())
                    .sorted(Comparator.comparing(ScheduleRkiKeys::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }

        if(storeAssociatedRki.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    STORE_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND, messages.get(STORE_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND), new Throwable());
        }

        log.info("<-- Inside ScheduledRkiMngService getAllStoreRelatedRkis()");
        return prepareScheduleRkiResponse(storeAssociatedRki, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleRkiResponse getAllMerchantRelatedRkiKeys(GetMerchantAssociatedScheduledRKIRequest request) {
        evaluate(request.getApiInContext());

        checkAndValidateIfUserIsMerchant(request.getGtmsCommonRequest().getId(), request.getApiInContext(), merchantDetailsRepository, messages);
        merchantDetailsRepository.findByIdAndIsDeleted(request.getGtmsCommonRequest().getId(),false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        log.info("--> Inside ScheduledRkiMngService getAllMerchantRelatedRkis()");
        UUID merchantId = request.getGtmsCommonRequest().getId();
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleRkiKeys> page = scheduledRkiKeysRepository.findAllByMerchantIdAndIsDeletedFalse(merchantId, pageable);
        List<ScheduleRkiKeys> sortedScheduleRkiList;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedScheduleRkiList = page.getContent();
            sortedScheduleRkiList.forEach(scheduleRkiKeys ->
                    storeDetailsRepository.findByIdAndIsDeleted(scheduleRkiKeys.getStoreId(), false)
                            .ifPresent(storeDetails -> scheduleRkiKeys.setStoreName(storeDetails.getName())));
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedScheduleRkiList = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedScheduleRkiList = scheduledRkiKeysRepository
                    .findByMerchantId(merchantId)
                    .orElse(Collections.emptyList())
                    .stream()
                    .filter(scheduleParam -> !scheduleParam.getIsDeleted())
                    .sorted(Comparator.comparing(ScheduleRkiKeys::getUpdatedTs))
                    .map(scheduleRkiKeys -> {
                        storeDetailsRepository.findByIdAndIsDeleted(scheduleRkiKeys.getStoreId(), false)
                                .ifPresent(storeDetails -> scheduleRkiKeys.setStoreName(storeDetails.getName()));
                        return scheduleRkiKeys;
                    })
                    .toList()
                    .reversed();
            pageDetails = null;
        }

        if(sortedScheduleRkiList.isEmpty() && (pageDetails == null || pageDetails.getTotalElements() == 0)){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MERCHANT_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND, messages.get(MERCHANT_ASSOCIATED_SCHEDULE_RKI_NOT_FOUND), new Throwable());
        }

        log.info("<-- Inside ScheduledRkiMngService getAllMerchantRelatedRkis()");
        return prepareScheduleRkiResponse(sortedScheduleRkiList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleRkiResponse getAllScheduleRki(PaginationRequest request) {
        log.info("--> Inside ScheduledRkiMngService getAllScheduleRki()");
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);

        Pageable pageable = PaginationUtil.getPageable(request);
        Page<ScheduleRkiKeys> page;
        if (fetchedMerchantDetails != null) {
            page = scheduledRkiKeysRepository.findAllByMerchantIdAndIsDeletedFalse(fetchedMerchantDetails.getId(), pageable);
        } else {
            page = scheduledRkiKeysRepository.findAllByIsDeletedFalse(pageable);
        }

        List<ScheduleRkiKeys> sortedAllRki;
        PageDetails pageDetails;
        if (page != null && page.hasContent()) {
            sortedAllRki = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else if (page != null && page.getTotalElements() > 0) {
            sortedAllRki = Collections.emptyList();
            pageDetails = PageDetails.fromPage(page);
        } else {
            sortedAllRki = scheduledRkiKeysRepository
                    .findAll()
                    .stream()
                    .filter(scheduleRkiKeys -> !scheduleRkiKeys.getIsDeleted())
                    .filter(scheduleRkiKeys -> fetchedMerchantDetails == null || scheduleRkiKeys.getMerchantId().equals(fetchedMerchantDetails.getId()))
                    .sorted(Comparator.comparing(ScheduleRkiKeys::getUpdatedTs))
                    .toList()
                    .reversed();
            pageDetails = null;
        }
        log.info("<-- Inside ScheduledRkiMngService getAllScheduleRki()");
        return prepareScheduleRkiResponse(sortedAllRki, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleRkiResponse updateScheduleRkiAcknowledgement(RkiScheduleAckRequest request) {
        evaluate(request.getApiInContext());
        log.info("--> Inside ScheduledRkiService updateNextCommandBySerialNumbers()");
        String serialNumber = request.getSerialNumber();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(serialNumber, Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }

        ScheduleRkiKeys scheduleRkiKeys = null;
        List<ScheduleRkiKeys> scheduledRkiDetailsList = scheduledRkiKeysRepository
                .findBySerialNumberAndIsDeleted(serialNumber, false)
                .orElse(Collections.emptyList())
                .stream()
                .filter(files -> files.getStatus().equals(ScheduleStatus.ACTIVE))
                .sorted(Comparator.comparing(ScheduleRkiKeys :: getUpdatedTs))
                .toList()
                .reversed();

        if (scheduledRkiDetailsList.isEmpty()){
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND, messages.get(ACTIVE_STATUS_SCHEDULE_RKI_ARE_NOT_FOUND), new Throwable());
        }
        scheduleRkiKeys = scheduledRkiDetailsList.getFirst();

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(),false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));

        if(merchantDetails.getCurrentRkiCount() <= 0) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    MAX_RKI_COUNT_LIMIT_REACHED, messages.get(MAX_RKI_COUNT_LIMIT_REACHED), new Throwable());
        }

        if(request.getStatus().equals(ScheduleStatus.COMPLETED)){
            MerchantDetails cloneMerchant = GTMSCommonUtils.copyProperties(MerchantDetails.class, merchantDetails);
            merchantDetails.setCurrentRkiCount(merchantDetails.getCurrentRkiCount() - 1);
            merchantDetails.setUpdatedTs(Timestamp.from(Instant.now()));
            merchantDetails.setUpdatedBy(GTMSCommonUtils.getUserName());
            MerchantDetails updateMerchantDetails = merchantDetailsRepository.save(merchantDetails);
            Changeset merchantChangeSet = GTMSCommonUtils.getChangeSet(cloneMerchant, updateMerchantDetails);
            AuditDetails merchantAuditDetails = GTMSCommonUtils
                    .prepareAuditDetails(merchantChangeSet, updateMerchantDetails.getId(), EventType.MERCHANT, EventSubType.UPDATE, "Updated Current rki count" );
            auditDetailsRepository.save(merchantAuditDetails);
            log.info("Inside ScheduledRkiService updated merchant current rki count to {}", updateMerchantDetails.getCurrentRkiCount());
            if(updateMerchantDetails.getCurrentRkiCount() <= 0){
                updateCurrentScheduleRKIsStatusToCancelDueToLimitReached(updateMerchantDetails.getId(), request.getSerialNumber());
            }
        }

        log.info("Inside ScheduledRkiService preparing rkiKeysActionStatus.");
        RkiKeysActionStatus rkiKeysActionStatus = RkiKeysActionStatus.builder()
                .serialNumber(serialNumber)
                .rkiActionType(request.getRkiActionType())
                .status(request.getStatus())
                .rkiAcknowledgement(request.getRkiAcknowledgement())
                .createdTs(Timestamp.from(Instant.now()))
                .updatedTs(Timestamp.from(Instant.now()))
                .createdBy(GTMSCommonUtils.getUserName())
                .updatedBy(GTMSCommonUtils.getUserName())
                .isDeleted(false)
                .build();
        keysActionStatusRepository.save(rkiKeysActionStatus);
        log.info("Inside ScheduledRkiService rkiKeysActionStatus record inserted successfully.");

        String message = "Serial Number "+ serialNumber +" rki Status Updated successfully";
        if(scheduleRkiKeys != null){
            ScheduleRkiKeys cloneScheduleRkiKeys = GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, scheduleRkiKeys);
            scheduleRkiKeys.setStatus(request.getStatus());
            scheduleRkiKeys.setUpdatedBy(GTMSCommonUtils.getUserName());
            scheduleRkiKeys.setUpdatedTs(Timestamp.from(Instant.now()));
            ScheduleRkiKeys updatedScheduleRkiKeys = scheduledRkiKeysRepository.save(scheduleRkiKeys);
            String auditMessage = "Serial Number Status Updated successfully";
            Changeset changeSet = GTMSCommonUtils.getChangeSet(cloneScheduleRkiKeys, updatedScheduleRkiKeys);
            AuditDetails auditDetails = GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleRkiKeys.getId(), request.getEventType(), request.getEventSubType(), auditMessage);
            auditDetailsRepository.save(auditDetails);
            log.info("<-- Schedule rki keys status updated and audited successfully....!");
        }
        return prepareScheduleRkiResponse(message, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    public void updateCurrentScheduleRKIsStatusToCancelDueToLimitReached(UUID merchantId, String serialNumber) {
        Map<UUID, ScheduleRkiKeys> scheduleRkiKeysById = new HashMap<>();
        List<ScheduleRkiKeys> cancelledMerchantScheduleRkiList = scheduledRkiKeysRepository
                .findByMerchantId(merchantId)
                .orElse(Collections.emptyList())
                .stream()
                .filter(scheduleRkiKeys -> !scheduleRkiKeys.getIsDeleted())
                .filter(scheduleRkiKeys -> !scheduleRkiKeys.getSerialNumber().equals(serialNumber))
                .map(scheduleRkiKeys -> {
                            scheduleRkiKeysById.put(scheduleRkiKeys.getId(), GTMSCommonUtils.copyProperties(ScheduleRkiKeys.class, scheduleRkiKeys));
                            scheduleRkiKeys.setStatus(ScheduleStatus.CANCELED);
                            scheduleRkiKeys.setUpdatedBy(GTMSCommonUtils.getUserName());
                            scheduleRkiKeys.setUpdatedTs(Timestamp.from(Instant.now()));
                            return scheduleRkiKeys;
                        }
                ).toList();

        List<ScheduleRkiKeys> persistedInfoList = scheduledRkiKeysRepository.saveAll(cancelledMerchantScheduleRkiList);
        List<AuditDetails> auditDetailsList = persistedInfoList
                .stream()
                .map(scheduleRkiKeys -> {
                    String auditMessage = "Serial number : " + scheduleRkiKeys.getSerialNumber() + ", scheduleRkiKeys status is updated to CANCELLED due to : " + messages.get(MAX_RKI_COUNT_LIMIT_REACHED);
                    log.info(auditMessage);
                    Changeset changeSet = GTMSCommonUtils.getChangeSet(scheduleRkiKeysById.get(scheduleRkiKeys.getId()), scheduleRkiKeys);
                    return GTMSCommonUtils.prepareAuditDetails(changeSet, scheduleRkiKeys.getId(), EventType.SCHEDULERKIKEYS, EventSubType.UPDATE, auditMessage);
                })
                .toList();
        auditDetailsRepository.saveAll(auditDetailsList);
    }

    public ScheduleRkiResponse fetchAllRkiKeysActionStatus(PaginationRequest request) {
        log.info("--> Inside ScheduledRkiMngService fetchAllRkiKeysActionStatus()");
        evaluate(request.getApiInContext());
        MerchantDetails fetchedMerchantDetails = fetchMerchantDetailsIfUserIsMerchant(request.getApiInContext(), merchantDetailsRepository, messages);
        Pageable pageable = PaginationUtil.getPageable(request);
        Page<RkiKeysActionStatus> page;
        if(fetchedMerchantDetails != null){
            List<DeviceDetails> allDevices = deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList());
            Set<String> serialNumberList = allDevices.stream().map(DeviceDetails::getSerialNumber).collect(Collectors.toSet());
            page = keysActionStatusRepository.findAllBySerialNumberInAndIsDeletedFalse(serialNumberList, pageable);
        } else {
            page = keysActionStatusRepository.findAllByIsDeletedFalse(pageable);
        }

        List<RkiKeysActionStatus> rkiKeysActionStatusList;
        PageDetails pageDetails;
        if (page != null) {
            rkiKeysActionStatusList = page.getContent();
            pageDetails = PageDetails.fromPage(page);
        } else {
            if (fetchedMerchantDetails != null) {
                List<DeviceDetails> allDevices = deviceDetailsRepository.findAllByMerchantId(fetchedMerchantDetails.getId()).orElse(Collections.emptyList());
                Set<String> serialNumberList = allDevices.stream().map(DeviceDetails::getSerialNumber).collect(Collectors.toSet());
                rkiKeysActionStatusList = keysActionStatusRepository
                        .findAllByIsDeletedFalse()
                        .stream()
                        .filter(rkiKeysActionStatus -> serialNumberList.contains(rkiKeysActionStatus.getSerialNumber()))
                        .toList()
                        .reversed();
            } else {
                rkiKeysActionStatusList = keysActionStatusRepository
                        .findAllByIsDeletedFalse()
                        .stream()
                        .toList()
                        .reversed();
            }
            Page<RkiKeysActionStatus> fallbackPaged = PaginationUtil.paginateList(rkiKeysActionStatusList, pageable);
            rkiKeysActionStatusList = fallbackPaged.getContent();
            pageDetails = PageDetails.fromPage(fallbackPaged);
        }
        log.info("<-- Inside ScheduledRkiMngService fetchAllRkiKeysActionStatus()");
        return prepareScheduleRkiResponse(rkiKeysActionStatusList, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE), pageDetails);
    }

    public ScheduleRkiResponse getMaxRkiCountLimit(GetBySerialNumberRequest request) {
        log.info("--> Inside ScheduledRkiMngService getMaxRkiCount()");
        evaluate(request.getApiInContext());
        String inputRefId = request.getApiInContext().getInputRefId();
        DeviceDetails deviceDetails = deviceDetailsRepository.findBySerialNumberAndIsDeleted(request.getSerialNumber(), Boolean.FALSE);
        if(isNull(deviceDetails)) {
            throw new CommonValidationException(request.getApiInContext().getInputRefId(),
                    INVALID_DEVICE, messages.get(INVALID_DEVICE), new Throwable());
        }
        if (deviceDetails.getStatus().equals(StatusType.BLOCK)) {
            throw new CommonValidationException(inputRefId,
                    DEVICE_BLOCKED, messages.get(DEVICE_BLOCKED), new Throwable());
        }

        MerchantDetails merchantDetails = merchantDetailsRepository.findByIdAndIsDeleted(deviceDetails.getMerchantId(),false)
                .orElseThrow(()->
                        new CommonValidationException(request.getApiInContext().getInputRefId(),
                                INVALID_MERCHANT_ID, messages.get(INVALID_MERCHANT_ID), new Throwable()));
        Map<String, Integer> map = new HashMap<>();
        map.put("maxRkiCountLimit", merchantDetails.getCurrentRkiCount());
        log.info("<-- Inside ScheduledRkiMngService getMaxRkiCount()");
        return prepareScheduleRkiResponse(map, request.getApiInContext().getInputRefId(), messages.get(AppErrorConstants.SUCCESS_CODE));
    }

    @Override
    public void evaluate(CreateScheduledRkiRequest request) throws CommonValidationException {
        //
    }

}
